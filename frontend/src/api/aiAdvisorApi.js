import axiosInstance from './axiosConfig';

export const sendAiAdvisorMessage = (message, history = [], month, year) =>
  axiosInstance.post(
    '/api/ai-advisor/chat',
    { message, history, month, year },
    { skipAuthRedirect: true }
  );

export const getAiExpenseAnalysis = (month, year) =>
  axiosInstance.get('/api/ai-advisor/expense-analysis', {
    params: { month, year },
    skipAuthRedirect: true,
  });

export const getAiRecommendations = (month, year) =>
  axiosInstance.get('/api/ai-advisor/recommendations', {
    params: { month, year },
    skipAuthRedirect: true,
  });
