import { useEffect, useState } from 'react'
import { Banknote, CalendarCheck2, CircleDollarSign, ClipboardList } from 'lucide-react'
import { getDashboardResumen } from '@/api/dashboardApi'
import { Alert, LoadingBlock, PageHeader } from '@/components/ui/UI'
import { getErrorMessage, money } from '@/utils/format'
import {
  BarberRanking,
  MetricCard,
  RecentReservations,
  ReservationStatus,
  RevenueTrend,
  ServiceRanking,
} from './DashboardWidgets'
import './DashboardPage.css'

const monthNames = [
  'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
  'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
]

export default function DashboardPage() {
  const currentYear = new Date().getFullYear()
  const [year, setYear] = useState(currentYear)
  const [month, setMonth] = useState('')
  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const load = async () => {
      setLoading(true)
      setError('')
      try {
        const response = await getDashboardResumen(year, month)
        if (active) setSummary(response.data)
      } catch (errorValue) {
        if (active) setError(getErrorMessage(errorValue))
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [year, month])

  const titlePeriod = month ? `${monthNames[Number(month) - 1]} ${year}` : `Año ${year}`

  return <div className="finance-dashboard">
    <PageHeader
      title="Resumen de facturación"
      description="Reservas, servicios y rendimiento en un solo vistazo."
      action={<div className="period-filters">
        <label><span>Año</span><select className="input" value={year} onChange={(event) => setYear(Number(event.target.value))}>{Array.from({ length: 10 }, (_, index) => currentYear - index).map((value) => <option key={value} value={value}>{value}</option>)}</select></label>
        <label><span>Mes</span><select className="input" value={month} onChange={(event) => setMonth(event.target.value)}><option value="">Todo el año</option>{monthNames.map((name, index) => <option key={name} value={index + 1}>{name}</option>)}</select></label>
      </div>}
    />

    <div className="finance-period-line"><span className="period-dot" />Periodo: <strong>{titlePeriod}</strong></div>
    <Alert message={error} />
    {loading && !summary ? <LoadingBlock /> : summary && <>
      <section className="finance-metrics-grid">
        <MetricCard label="Ingresos completados estimados" value={money(summary.ingresosCompletadosEstimados)} detail={`${summary.reservasCompletadas} reservas completadas`} icon={CircleDollarSign} tone="green" />
        <MetricCard label="Valor confirmado pendiente" value={money(summary.valorConfirmadoPendiente)} detail={`${summary.reservasConfirmadas} reservas confirmadas`} icon={CalendarCheck2} tone="gold" />
        <MetricCard label="Valor de reservas no canceladas" value={money(summary.valorReservasNoCanceladas)} detail="Completadas + confirmadas" icon={Banknote} tone="charcoal" />
        <MetricCard label="Reservas del periodo" value={summary.totalReservas.toLocaleString('es-CO')} detail={`${summary.reservasCanceladas} canceladas`} icon={ClipboardList} tone="blue" />
      </section>

      <div className="finance-disclaimer"><strong>Nota de lectura</strong><span>El sistema registra reservas, no pagos. “Ingresos completados estimados” usa reservas marcadas como completadas; no representa cobros conciliados.</span></div>

      <section className="finance-primary-grid">
        <RevenueTrend data={summary.tendencia} />
        <ReservationStatus summary={summary} />
      </section>

      <section className="finance-secondary-grid">
        <ServiceRanking items={summary.servicios} />
        <BarberRanking items={summary.barberos} />
      </section>

      <RecentReservations items={summary.recientes} />
    </>}
    {loading && summary && <div className="dashboard-refresh"><LoadingBlock /></div>}
  </div>
}
