<#
.SYNOPSIS
    Live end-to-end API verification script for SkillConnect microservices.
.DESCRIPTION
    Exercises positive and negative REST API contracts across Auth Service (8081),
    Course Service (8082), and Enrollment Service (8083), including RBAC, Bean Validation,
    duplicate conflict detection, IDOR protection, and test-course cleanup.
#>

[CmdletBinding()]
param(
    [string]$AuthBaseUrl = "http://localhost:8081",
    [string]$CourseBaseUrl = "http://localhost:8082",
    [string]$EnrollmentBaseUrl = "http://localhost:8083",
    [string]$AdminEmail = "admin@skillconnect.com",
    [string]$AdminPassword = "Admin@123"
)

$ErrorActionPreference = "Stop"

$script:TotalChecks = 0
$script:PassedChecks = 0

function Invoke-ApiRequest {
    param(
        [Parameter(Mandatory = $true)]
        [ValidateSet("GET", "POST", "PUT", "DELETE")]
        [string]$Method,

        [Parameter(Mandatory = $true)]
        [string]$Uri,

        [string]$Token = "",

        [object]$Body = $null
    )

    $headers = @{
        "Accept" = "application/json"
    }
    if (-not [string]::IsNullOrWhiteSpace($Token)) {
        $headers["Authorization"] = "Bearer $Token"
    }

    $requestParams = @{
        Method          = $Method
        Uri             = $Uri
        Headers         = $headers
        UseBasicParsing = $true
        TimeoutSec      = 10
    }

    if ($null -ne $Body) {
        $requestParams["ContentType"] = "application/json"
        $requestParams["Body"] = ($Body | ConvertTo-Json -Depth 10 -Compress)
    }

    $statusCode = 0
    $rawContent = ""
    $errorDetail = ""

    try {
        $response = Invoke-WebRequest @requestParams
        $statusCode = [int]$response.StatusCode
        $rawContent = $response.Content
    }
    catch {
        $httpResponse = $_.Exception.Response
        if ($null -ne $httpResponse) {
            $statusCode = [int]$httpResponse.StatusCode
            if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
                $rawContent = $_.ErrorDetails.Message
            }
        }
        else {
            $errorDetail = $_.Exception.Message
        }
    }

    $parsedJson = $null
    if (-not [string]::IsNullOrWhiteSpace($rawContent)) {
        try {
            $parsedJson = $rawContent | ConvertFrom-Json
        }
        catch {
            $parsedJson = $null
        }
    }

    return [PSCustomObject]@{
        StatusCode  = $statusCode
        Content     = $rawContent
        Json        = $parsedJson
        ErrorDetail = $errorDetail
    }
}

function Assert-ApiCheck {
    param(
        [Parameter(Mandatory = $true)]
        [string]$Name,

        [Parameter(Mandatory = $true)]
        [int]$ExpectedStatus,

        [Parameter(Mandatory = $true)]
        [psobject]$Result,

        [scriptblock]$ExtraAssertion = $null
    )

    $script:TotalChecks++

    $statusMatched = ($Result.StatusCode -eq $ExpectedStatus)
    $extraPassed = $true
    $extraReason = ""

    if ($statusMatched -and $null -ne $ExtraAssertion) {
        try {
            $extraOutcome = & $ExtraAssertion $Result
            if ($extraOutcome -is [bool] -and -not $extraOutcome) {
                $extraPassed = $false
                $extraReason = "Custom payload assertion returned false"
            }
        }
        catch {
            $extraPassed = $false
            $extraReason = $_.Exception.Message
        }
    }

    if ($statusMatched -and $extraPassed) {
        $script:PassedChecks++
        Write-Host ("[PASS] {0} (HTTP {1})" -f $Name, $Result.StatusCode) -ForegroundColor Green
        return $true
    }

    $detail = if ($Result.StatusCode -eq 0 -and -not [string]::IsNullOrWhiteSpace($Result.ErrorDetail)) {
        $Result.ErrorDetail
    }
    elseif (-not $statusMatched) {
        "Expected HTTP $ExpectedStatus, got HTTP $($Result.StatusCode)"
    }
    else {
        $extraReason
    }

    Write-Host ("[FAIL] {0} - {1}" -f $Name, $detail) -ForegroundColor Red
    return $false
}

$timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$studentEmail = "student_${timestamp}@skillconnect.com"
$studentPassword = "Password@123"
$studentToken = ""
$studentId = $null
$adminToken = ""
$createdCourseId = $null

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host " SkillConnect Live API Verification" -ForegroundColor Cyan
Write-Host " Student Email: $studentEmail" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

try {
    # 1-3: Service Health Checks (200)
    $authHealth = Invoke-ApiRequest -Method GET -Uri "$AuthBaseUrl/api/health"
    Assert-ApiCheck -Name "Auth Service health check" -ExpectedStatus 200 -Result $authHealth -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($r.Json.status -eq "UP")
    } | Out-Null

    $courseHealth = Invoke-ApiRequest -Method GET -Uri "$CourseBaseUrl/api/health"
    Assert-ApiCheck -Name "Course Service health check" -ExpectedStatus 200 -Result $courseHealth -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($r.Json.status -eq "UP")
    } | Out-Null

    $enrollHealth = Invoke-ApiRequest -Method GET -Uri "$EnrollmentBaseUrl/api/health"
    Assert-ApiCheck -Name "Enrollment Service health check" -ExpectedStatus 200 -Result $enrollHealth -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($r.Json.status -eq "UP")
    } | Out-Null

    # 4: Register Student (201)
    $registerRes = Invoke-ApiRequest -Method POST -Uri "$AuthBaseUrl/api/auth/register" -Body @{
        fullName = "Verification Student"
        email    = $studentEmail
        password = $studentPassword
    }
    $regOk = Assert-ApiCheck -Name "Register unique student" -ExpectedStatus 201 -Result $registerRes -ExtraAssertion {
        param($r)
        ($null -ne $r.Json) -and
        (-not [string]::IsNullOrWhiteSpace($r.Json.token)) -and
        ($null -ne $r.Json.user.id) -and
        ($r.Json.user.role -eq "STUDENT")
    }
    if ($regOk) {
        $studentToken = $registerRes.Json.token
        $studentId = [long]$registerRes.Json.user.id
    }

    # 5: Register Duplicate Email (409)
    $dupRegRes = Invoke-ApiRequest -Method POST -Uri "$AuthBaseUrl/api/auth/register" -Body @{
        fullName = "Duplicate Student"
        email    = $studentEmail
        password = $studentPassword
    }
    Assert-ApiCheck -Name "Reject duplicate email registration" -ExpectedStatus 409 -Result $dupRegRes | Out-Null

    # 6: Login Admin (200)
    $adminLoginRes = Invoke-ApiRequest -Method POST -Uri "$AuthBaseUrl/api/auth/login" -Body @{
        email    = $AdminEmail
        password = $AdminPassword
    }
    $adminOk = Assert-ApiCheck -Name "Login as seeded ADMIN" -ExpectedStatus 200 -Result $adminLoginRes -ExtraAssertion {
        param($r)
        ($null -ne $r.Json) -and
        (-not [string]::IsNullOrWhiteSpace($r.Json.token)) -and
        ($r.Json.user.role -eq "ADMIN")
    }
    if ($adminOk) {
        $adminToken = $adminLoginRes.Json.token
    }

    # 7: Login Invalid Password (401)
    $badLoginRes = Invoke-ApiRequest -Method POST -Uri "$AuthBaseUrl/api/auth/login" -Body @{
        email    = $AdminEmail
        password = "WrongPassword@999"
    }
    Assert-ApiCheck -Name "Reject invalid login password" -ExpectedStatus 401 -Result $badLoginRes | Out-Null

    # 8: Get Current User /api/auth/me (200)
    $meRes = Invoke-ApiRequest -Method GET -Uri "$AuthBaseUrl/api/auth/me" -Token $studentToken
    Assert-ApiCheck -Name "Fetch authenticated student profile (/api/auth/me)" -ExpectedStatus 200 -Result $meRes -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($r.Json.email -eq $studentEmail)
    } | Out-Null

    # 9: Get All Courses (200)
    $allCoursesRes = Invoke-ApiRequest -Method GET -Uri "$CourseBaseUrl/api/courses"
    Assert-ApiCheck -Name "Get all courses" -ExpectedStatus 200 -Result $allCoursesRes | Out-Null

    # 10: Search Courses (200)
    $searchCoursesRes = Invoke-ApiRequest -Method GET -Uri "$CourseBaseUrl/api/courses/search?title=Spring"
    Assert-ApiCheck -Name "Search courses by title" -ExpectedStatus 200 -Result $searchCoursesRes | Out-Null

    # 11: Create Course as Admin (201)
    $createCourseRes = Invoke-ApiRequest -Method POST -Uri "$CourseBaseUrl/api/courses" -Token $adminToken -Body @{
        title       = "PS Verification Course $timestamp"
        category    = "QA & Testing"
        description = "Automated verification course created by PowerShell live API test script."
        duration    = "6 Weeks"
        trainer     = "SkillConnect QA"
        fee         = 2499.00
    }
    $courseOk = Assert-ApiCheck -Name "Create course as ADMIN" -ExpectedStatus 201 -Result $createCourseRes -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($null -ne $r.Json.id)
    }
    if ($courseOk) {
        $createdCourseId = [long]$createCourseRes.Json.id
    }

    # 12: Create Course as Student (403)
    $studentCourseRes = Invoke-ApiRequest -Method POST -Uri "$CourseBaseUrl/api/courses" -Token $studentToken -Body @{
        title       = "Forbidden Student Course"
        category    = "Backend"
        description = "Students must not be permitted to create courses in the catalog."
        duration    = "4 Weeks"
        trainer     = "Student"
        fee         = 999.00
    }
    Assert-ApiCheck -Name "Reject course creation by STUDENT (RBAC)" -ExpectedStatus 403 -Result $studentCourseRes | Out-Null

    # 13: Create Course Invalid Payload (400)
    $invalidCourseRes = Invoke-ApiRequest -Method POST -Uri "$CourseBaseUrl/api/courses" -Token $adminToken -Body @{
        title       = ""
        category    = "X"
        description = "Short"
        duration    = ""
        trainer     = ""
        fee         = -10.00
    }
    Assert-ApiCheck -Name "Reject invalid course payload (Bean Validation)" -ExpectedStatus 400 -Result $invalidCourseRes | Out-Null

    # 14: Update Course as Admin (200)
    $targetCourseId = if ($null -ne $createdCourseId) { $createdCourseId } else { 0 }
    $updateCourseRes = Invoke-ApiRequest -Method PUT -Uri "$CourseBaseUrl/api/courses/$targetCourseId" -Token $adminToken -Body @{
        title       = "PS Verification Course $timestamp (Updated)"
        category    = "QA & Testing"
        description = "Updated automated verification course created by PowerShell live API test script."
        duration    = "8 Weeks"
        trainer     = "SkillConnect QA"
        fee         = 2999.00
    }
    Assert-ApiCheck -Name "Update course as ADMIN" -ExpectedStatus 200 -Result $updateCourseRes | Out-Null

    # 15: Get Missing Course (404)
    $missingCourseRes = Invoke-ApiRequest -Method GET -Uri "$CourseBaseUrl/api/courses/99999"
    Assert-ApiCheck -Name "Return 404 for missing course (/api/courses/99999)" -ExpectedStatus 404 -Result $missingCourseRes | Out-Null

    # 16: Enroll Student (201)
    $enrollRes = Invoke-ApiRequest -Method POST -Uri "$EnrollmentBaseUrl/api/enrollments" -Token $studentToken -Body @{
        courseId = $targetCourseId
    }
    Assert-ApiCheck -Name "Enroll student in created course" -ExpectedStatus 201 -Result $enrollRes -ExtraAssertion {
        param($r)
        ($null -ne $r.Json) -and
        ([long]$r.Json.studentId -eq $studentId) -and
        ([long]$r.Json.courseId -eq $targetCourseId)
    } | Out-Null

    # 17: Duplicate Enrollment (409)
    $dupEnrollRes = Invoke-ApiRequest -Method POST -Uri "$EnrollmentBaseUrl/api/enrollments" -Token $studentToken -Body @{
        courseId = $targetCourseId
    }
    Assert-ApiCheck -Name "Reject duplicate enrollment" -ExpectedStatus 409 -Result $dupEnrollRes | Out-Null

    # 18: Enroll as Admin (403)
    $adminEnrollRes = Invoke-ApiRequest -Method POST -Uri "$EnrollmentBaseUrl/api/enrollments" -Token $adminToken -Body @{
        courseId = $targetCourseId
    }
    Assert-ApiCheck -Name "Reject enrollment by ADMIN (RBAC)" -ExpectedStatus 403 -Result $adminEnrollRes | Out-Null

    # 19: IDOR Spoofing Attempt — Student enrolling another studentId (403)
    $spoofedStudentId = if ($null -ne $studentId) { $studentId + 1 } else { 99999 }
    $idorEnrollRes = Invoke-ApiRequest -Method POST -Uri "$EnrollmentBaseUrl/api/enrollments" -Token $studentToken -Body @{
        studentId = $spoofedStudentId
        courseId  = $targetCourseId
    }
    Assert-ApiCheck -Name "Block IDOR spoofing on POST /api/enrollments" -ExpectedStatus 403 -Result $idorEnrollRes | Out-Null

    # 20: Get Student Enrollments (200)
    $targetStudentId = if ($null -ne $studentId) { $studentId } else { 0 }
    $listEnrollRes = Invoke-ApiRequest -Method GET -Uri "$EnrollmentBaseUrl/api/enrollments/student/$targetStudentId" -Token $studentToken
    Assert-ApiCheck -Name "Get student enrollments" -ExpectedStatus 200 -Result $listEnrollRes | Out-Null

    # 21: IDOR Read Attempt — Student reading another studentId enrollments (403)
    $idorReadRes = Invoke-ApiRequest -Method GET -Uri "$EnrollmentBaseUrl/api/enrollments/student/$spoofedStudentId" -Token $studentToken
    Assert-ApiCheck -Name "Block IDOR read on GET /api/enrollments/student/{otherId}" -ExpectedStatus 403 -Result $idorReadRes | Out-Null

    # 22: Check Enrollment Status (200)
    $checkEnrollRes = Invoke-ApiRequest -Method GET -Uri "$EnrollmentBaseUrl/api/enrollments/check?studentId=$targetStudentId&courseId=$targetCourseId" -Token $studentToken
    Assert-ApiCheck -Name "Check enrollment status" -ExpectedStatus 200 -Result $checkEnrollRes -ExtraAssertion {
        param($r) ($null -ne $r.Json) -and ($r.Json.enrolled -eq $true)
    } | Out-Null
}
finally {
    # 23: Cleanup — Delete created test course as Admin (204)
    if ($null -ne $createdCourseId -and -not [string]::IsNullOrWhiteSpace($adminToken)) {
        $deleteRes = Invoke-ApiRequest -Method DELETE -Uri "$CourseBaseUrl/api/courses/$createdCourseId" -Token $adminToken
        Assert-ApiCheck -Name "Cleanup: Delete test course as ADMIN" -ExpectedStatus 204 -Result $deleteRes | Out-Null
    }
    else {
        $script:TotalChecks++
        Write-Host "[FAIL] Cleanup: Delete test course as ADMIN - No createdCourseId or adminToken available" -ForegroundColor Red
    }
}

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host (" Passed: {0} / {1}" -f $script:PassedChecks, $script:TotalChecks) -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan

if ($script:PassedChecks -ne $script:TotalChecks) {
    exit 1
}
exit 0
