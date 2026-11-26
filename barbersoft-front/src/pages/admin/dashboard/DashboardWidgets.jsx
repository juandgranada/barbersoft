import { CalendarDays, Scissors, TrendingUp, Users } from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { Badge, Card, EmptyState } from '@/components/ui/UI'
import { dateTime, money } from '@/utils/format'

const COLORS = { CONFIRMADA: '#d4af37', COMPLETADA: '#28a36a', CANCELADA: '#d95850' }
const STATUS_LABELS = { CONFIRMADA: 'Confirmadas', COMPLETADA: 'Completadas', CANCELADA: 'Canceladas' }

export function MetricCard({ label, value, detail, icon: Icon, tone }) {
  return <Card className="finance-metric">
    <div className={`finance-metric-icon ${tone}`}><Icon size={19} /></div>
    <div className="finance-metric-copy"><span>{label}</span><strong>{value}</strong><small>{detail}</small></div>
  </Card>
}

export function RevenueTrend({ data }) {
  const hasData = data.some((item) => item.valorConfirmado || item.ingresosCompletadosEstimados)
  return <Card className="finance-panel finance-trend-panel">
    <div className="finance-panel-heading"><div><h2>Facturación estimada</h2><p>Completadas y confirmadas, según reservas</p></div><TrendingUp size={19} /></div>
    {hasData ? <div className="finance-chart">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 6, left: 0, bottom: 0 }} barGap={3}>
          <CartesianGrid stroke="#ece9e1" vertical={false} />
          <XAxis dataKey="periodo" axisLine={false} tickLine={false} tick={{ fill: '#858078', fontSize: 11 }} dy={8} />
          <YAxis axisLine={false} tickLine={false} width={66} tick={{ fill: '#858078', fontSize: 10 }} tickFormatter={(value) => value >= 1000000 ? `$${(value / 1000000).toFixed(1)}m` : value >= 1000 ? `$${Math.round(value / 1000)}k` : `$${value}`} />
          <Tooltip formatter={(value, name) => [money(value), name === 'ingresosCompletadosEstimados' ? 'Completadas' : 'Confirmadas']} labelStyle={{ color: '#25231f' }} contentStyle={{ border: '1px solid #e8e4da', borderRadius: 8, fontSize: 12 }} />
          <Bar dataKey="ingresosCompletadosEstimados" name="ingresosCompletadosEstimados" fill="#27875c" radius={[4, 4, 0, 0]} maxBarSize={24} />
          <Bar dataKey="valorConfirmado" name="valorConfirmado" fill="#d4af37" radius={[4, 4, 0, 0]} maxBarSize={24} />
        </BarChart>
      </ResponsiveContainer>
    </div> : <EmptyState icon={TrendingUp} title="Sin actividad en este periodo" description="Los valores aparecerán cuando existan reservas." />}
    <div className="chart-legend"><span><i className="legend-completed" />Completadas estimadas</span><span><i className="legend-confirmed" />Confirmadas</span></div>
  </Card>
}

export function ReservationStatus({ summary }) {
  const data = [
    { name: 'CONFIRMADA', value: summary.reservasConfirmadas },
    { name: 'COMPLETADA', value: summary.reservasCompletadas },
    { name: 'CANCELADA', value: summary.reservasCanceladas },
  ].filter((item) => item.value > 0)

  return <Card className="finance-panel status-panel">
    <div className="finance-panel-heading"><div><h2>Estado de reservas</h2><p>{summary.totalReservas} en el periodo</p></div><CalendarDays size={19} /></div>
    {data.length ? <div className="status-chart-wrap">
      <div className="status-chart"><ResponsiveContainer width="100%" height="100%"><PieChart><Pie data={data} dataKey="value" nameKey="name" innerRadius="66%" outerRadius="92%" paddingAngle={3} stroke="none">{data.map((entry) => <Cell key={entry.name} fill={COLORS[entry.name]} />)}</Pie><Tooltip formatter={(value, name) => [value, STATUS_LABELS[name]]} contentStyle={{ border: '1px solid #e8e4da', borderRadius: 8, fontSize: 12 }} /></PieChart></ResponsiveContainer><div className="status-chart-total"><strong>{summary.totalReservas}</strong><span>citas</span></div></div>
      <div className="status-list">{['CONFIRMADA', 'COMPLETADA', 'CANCELADA'].map((state) => <div key={state}><span><i style={{ background: COLORS[state] }} />{STATUS_LABELS[state]}</span><strong>{summary[`reservas${state[0]}${state.slice(1).toLowerCase()}`] ?? (state === 'CONFIRMADA' ? summary.reservasConfirmadas : state === 'COMPLETADA' ? summary.reservasCompletadas : summary.reservasCanceladas)}</strong></div>)}</div>
    </div> : <EmptyState icon={CalendarDays} title="Sin reservas" description="No hay registros para mostrar." />}
  </Card>
}

export function ServiceRanking({ items }) {
  const max = Math.max(...items.map((item) => Number(item.valorReservado || 0)), 1)
  return <Card className="finance-panel ranking-panel">
    <div className="finance-panel-heading"><div><h2>Servicios con mayor facturación</h2><p>Valores de sus reservas no canceladas</p></div><Scissors size={19} /></div>
    {items.length ? <div className="ranking-list">{items.map((item, index) => <div className="ranking-row" key={item.servicioId}>
      <span className="ranking-index">{String(index + 1).padStart(2, '0')}</span><div className="ranking-main"><div className="ranking-meta"><strong>{item.nombre}</strong><small>{item.cantidad} {item.cantidad === 1 ? 'servicio' : 'servicios'}</small></div><div className="ranking-track"><span style={{ width: `${Math.max(5, Number(item.valorReservado || 0) / max * 100)}%` }} /></div></div><b>{money(item.valorReservado)}</b>
    </div>)}</div> : <EmptyState icon={Scissors} title="Sin servicios reservados" />}
  </Card>
}

export function BarberRanking({ items }) {
  const max = Math.max(...items.map((item) => Number(item.ingresosCompletadosEstimados || 0)), 1)
  return <Card className="finance-panel ranking-panel">
    <div className="finance-panel-heading"><div><h2>Rendimiento de barberos</h2><p>Estimado a partir de reservas completadas</p></div><Users size={19} /></div>
    {items.length ? <div className="ranking-list">{items.map((item) => <div className="ranking-row barber-ranking-row" key={item.barberoId}>
      <span className="barber-rank-avatar">{item.nombre?.trim()?.[0] || 'B'}</span><div className="ranking-main"><div className="ranking-meta"><strong>{item.nombre}</strong><small>{item.completadas} completadas · {item.reservas} no canceladas</small></div><div className="ranking-track"><span style={{ width: `${Math.max(5, Number(item.ingresosCompletadosEstimados || 0) / max * 100)}%` }} /></div></div><b>{money(item.ingresosCompletadosEstimados)}</b>
    </div>)}</div> : <EmptyState icon={Users} title="Sin actividad de barberos" />}
  </Card>
}

const statusTone = { CONFIRMADA: 'blue', COMPLETADA: 'green', CANCELADA: 'red' }
export function RecentReservations({ items }) {
  return <Card className="finance-panel recent-panel">
    <div className="finance-panel-heading"><div><h2>Reservas recientes</h2><p>Actividad del periodo seleccionado</p></div><CalendarDays size={19} /></div>
    {items.length ? <div className="recent-table-wrap"><table className="recent-table"><thead><tr><th>Reserva</th><th>Cliente</th><th>Barbero</th><th>Fecha</th><th>Valor</th><th>Estado</th></tr></thead><tbody>{items.map((item) => <tr key={item.id}><td className="recent-code">{item.codigoReserva}</td><td>{item.nombreCliente}</td><td>{item.nombreBarbero}</td><td>{dateTime(item.fechaInicio)}</td><td className="recent-amount">{money(item.total)}</td><td><Badge tone={statusTone[item.estado] || 'neutral'}>{item.estado}</Badge></td></tr>)}</tbody></table></div> : <EmptyState icon={CalendarDays} title="Todavía no hay reservas" />}
  </Card>
}
