import { courseClient } from './httpClients';

export const courseApi = {
  async getAllCourses() {
    const response = await courseClient.get('/api/courses');
    return response.data;
  },

  async searchCourses({ title, category } = {}) {
    const params = {};
    const trimmedTitle = title?.trim();
    const trimmedCategory = category?.trim();

    if (trimmedTitle) {
      params.title = trimmedTitle;
    }
    if (trimmedCategory) {
      params.category = trimmedCategory;
    }

    const response = await courseClient.get('/api/courses/search', { params });
    return response.data;
  },

  async getCourseById(id) {
    const response = await courseClient.get(`/api/courses/${id}`);
    return response.data;
  },

  async createCourse(payload) {
    const response = await courseClient.post('/api/courses', payload);
    return response.data;
  },

  async updateCourse(id, payload) {
    const response = await courseClient.put(`/api/courses/${id}`, payload);
    return response.data;
  },

  async deleteCourse(id) {
    await courseClient.delete(`/api/courses/${id}`);
  },
};
