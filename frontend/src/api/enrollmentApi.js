import { enrollmentClient } from './httpClients';

export const enrollmentApi = {
  async enrollInCourse(courseId) {
    const response = await enrollmentClient.post('/api/enrollments', {
      courseId: Number(courseId),
    });
    return response.data;
  },

  async getEnrollmentsByStudent(studentId) {
    const response = await enrollmentClient.get(`/api/enrollments/student/${studentId}`);
    return response.data;
  },

  async checkEnrollment(studentId, courseId) {
    const response = await enrollmentClient.get('/api/enrollments/check', {
      params: { studentId, courseId },
    });
    return response.data;
  },
};
