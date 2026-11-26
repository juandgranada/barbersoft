import client from './client'

export const getDashboardResumen = (anio, mes) => client.get('/api/dashboard/resumen', {
  params: { anio, ...(mes ? { mes } : {}) },
})
