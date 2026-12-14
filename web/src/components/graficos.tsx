import { Warning } from '@phosphor-icons/react'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Tooltip, XAxis, YAxis } from 'recharts'
import type { Dashboard, MesEvolucao, OrcamentoRealizado } from '../lib/api'
import { compacto, mesCurto, moeda, percentual } from '../lib/formato'

const eixo = { fill: 'var(--ink-2)', fontSize: 12 }

/** Dica dos gráficos: o valor é o destaque, o nome da série vem depois, com um traço na cor dela. */
function Dica({
  active,
  payload,
  label,
}: {
  active?: boolean
  payload?: ReadonlyArray<{ name?: unknown; value?: unknown; color?: string }>
  label?: unknown
}) {
  if (!active || !payload?.length) return null
  return (
    <div className="rounded-lg border border-line bg-surface px-3 py-2 text-[13px] shadow-lg">
      <p className="mb-1 text-ink-2">{String(label)}</p>
      {payload.map((item) => (
        <p key={String(item.name)} className="flex items-center gap-2">
          <span className="h-0.5 w-3 rounded-full" style={{ background: item.color }} />
          <strong className="font-semibold tabular-nums">{moeda(Number(item.value))}</strong>
          <span className="text-ink-2">{String(item.name)}</span>
        </p>
      ))}
    </div>
  )
}

function comRotulo(dados: MesEvolucao[]) {
  return dados.map((d) => ({ ...d, rotulo: mesCurto(d.mes) }))
}

/** Receitas e despesas lado a lado, mês a mês. Duas séries, uma escala. */
export function GraficoEvolucao({ dados }: { dados: MesEvolucao[] }) {
  return (
    <div>
      <ul className="mb-3 flex gap-4 text-[13px] text-ink-2">
        <li className="flex items-center gap-1.5">
          <span className="size-2.5 rounded-xs bg-series-1" /> Receitas
        </li>
        <li className="flex items-center gap-1.5">
          <span className="size-2.5 rounded-xs bg-series-2" /> Despesas
        </li>
      </ul>
      <BarChart
        responsive
        accessibilityLayer
        data={comRotulo(dados)}
        barGap={2}
        barCategoryGap="24%"
        margin={{ top: 4, right: 0, bottom: 0, left: 0 }}
        style={{ width: '100%', height: 260 }}
      >
        <CartesianGrid vertical={false} stroke="var(--line)" />
        <XAxis dataKey="rotulo" tickLine={false} axisLine={{ stroke: 'var(--axis)' }} tick={eixo} minTickGap={12} />
        <YAxis tickFormatter={compacto} tickLine={false} axisLine={false} tick={eixo} width={48} />
        <Tooltip content={<Dica />} cursor={{ fill: 'var(--line)', fillOpacity: 0.5 }} />
        {/* Troca de mês é ação repetida: as barras não animam. */}
        <Bar
          dataKey="receitas"
          name="Receitas"
          fill="var(--series-1)"
          radius={[4, 4, 0, 0]}
          maxBarSize={14}
          isAnimationActive={false}
        />
        <Bar
          dataKey="despesas"
          name="Despesas"
          fill="var(--series-2)"
          radius={[4, 4, 0, 0]}
          maxBarSize={14}
          isAnimationActive={false}
        />
      </BarChart>
    </div>
  )
}

/** O saldo somado mês a mês. Fica em gráfico próprio: junto das barras pediria um segundo eixo, e eixo duplo engana. */
export function GraficoAcumulado({ dados }: { dados: MesEvolucao[] }) {
  return (
    <AreaChart
      responsive
      accessibilityLayer
      data={comRotulo(dados)}
      margin={{ top: 4, right: 4, bottom: 0, left: 0 }}
      style={{ width: '100%', height: 260 }}
    >
      <CartesianGrid vertical={false} stroke="var(--line)" />
      <XAxis dataKey="rotulo" tickLine={false} axisLine={{ stroke: 'var(--axis)' }} tick={eixo} minTickGap={24} />
      <YAxis tickFormatter={compacto} tickLine={false} axisLine={false} tick={eixo} width={48} />
      <Tooltip content={<Dica />} cursor={{ stroke: 'var(--axis)' }} />
      <Area
        dataKey="acumulado"
        name="Saldo acumulado"
        type="linear"
        stroke="var(--series-1)"
        strokeWidth={2}
        strokeLinejoin="round"
        fill="var(--series-1)"
        fillOpacity={0.1}
        activeDot={{ r: 4, stroke: 'var(--surface)', strokeWidth: 2 }}
        isAnimationActive={false}
      />
    </AreaChart>
  )
}

/** Os mesmos números dos dois gráficos em tabela: para leitor de tela e para quem quer o valor exato. */
export function TabelaEvolucao({ dados }: { dados: MesEvolucao[] }) {
  return (
    <details className="mt-4 text-sm">
      <summary className="cursor-pointer text-ink-2 hover:text-ink">Ver os 12 meses em tabela</summary>
      <div className="mt-3 overflow-x-auto">
        <table className="w-full min-w-[520px] text-right tabular-nums">
          <thead className="text-[13px] text-ink-2">
            <tr>
              <th className="py-1.5 text-left font-medium">Mês</th>
              <th className="font-medium">Receitas</th>
              <th className="font-medium">Despesas</th>
              <th className="font-medium">Saldo</th>
              <th className="font-medium">Acumulado</th>
            </tr>
          </thead>
          <tbody>
            {dados.map((d) => (
              <tr key={d.mes} className="border-t border-line">
                <td className="py-1.5 text-left">{mesCurto(d.mes)}</td>
                <td>{moeda(d.receitas)}</td>
                <td>{moeda(d.despesas)}</td>
                <td>{moeda(d.saldo)}</td>
                <td>{moeda(d.acumulado)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </details>
  )
}

/** Barras ordenadas da maior para a menor, em uma cor só: comparar tamanhos é o trabalho, não distinguir séries. */
export function BarrasCategoria({ itens }: { itens: Dashboard['porCategoria'] }) {
  const maior = Math.max(...itens.map((i) => i.total))
  return (
    <ol className="grid gap-3.5">
      {itens.map((item) => (
        <li key={item.categoriaId} className="grid grid-cols-[minmax(0,1fr)_auto] gap-x-3 gap-y-1.5 text-sm">
          <span className="truncate">
            {item.nome} <span className="text-ink-2">{percentual(item.percentual)}</span>
          </span>
          <span className="tabular-nums">{moeda(item.total)}</span>
          <div className="col-span-2 h-2">
            <div
              className="h-full min-w-0.5 rounded-r-sm bg-series-1"
              style={{ width: `${(item.total / maior) * 100}%` }}
            />
          </div>
        </li>
      ))}
    </ol>
  )
}

const ESTADOS = {
  normal: 'var(--series-1)',
  alerta: 'var(--warning)',
  critico: 'var(--critical)',
}

/** Um medidor por orçamento. A cor muda com o estado, mas o texto ao lado sempre diz o mesmo com palavras. */
export function MedidorOrcamento({ orcamento: o }: { orcamento: OrcamentoRealizado }) {
  const estado = o.estourado ? 'critico' : o.percentual >= 80 ? 'alerta' : 'normal'
  const cor = ESTADOS[estado]
  const cheio = Math.min(o.percentual, 100)
  return (
    <div className="grid gap-1.5 text-sm">
      <div className="flex items-baseline justify-between gap-3">
        <span className="truncate font-medium">{o.nome}</span>
        <span className="shrink-0 tabular-nums text-ink-2">
          <span className="text-ink">{moeda(o.gasto)}</span> de {moeda(o.limite)}
        </span>
      </div>
      {/* biome-ignore lint/a11y/useSemanticElements: o meter nativo não aceita o estilo do trilho em todos os navegadores */}
      <div
        role="meter"
        aria-label={`Orçamento de ${o.nome}`}
        aria-valuemin={0}
        aria-valuemax={o.limite}
        aria-valuenow={o.gasto}
        aria-valuetext={`${moeda(o.gasto)} de ${moeda(o.limite)}`}
        className="h-2 overflow-hidden rounded-full"
        // O trilho é um passo claro da mesma cor do preenchimento, então o estado se lê na barra inteira.
        style={{ background: `color-mix(in oklab, ${cor} 22%, var(--surface))` }}
      >
        <div
          className="h-full transition-transform duration-300 ease-out-firm"
          style={{ background: cor, transform: `translateX(-${100 - cheio}%)` }}
        />
      </div>
      <p className="flex items-center gap-1.5 text-[13px] text-ink-2">
        {estado === 'critico' ? (
          <>
            <Warning size={15} weight="fill" className="text-critical-text" aria-hidden />
            <span className="text-critical-text">Passou {moeda(o.gasto - o.limite)} do limite</span>
          </>
        ) : estado === 'alerta' ? (
          <>
            <Warning size={15} weight="fill" aria-hidden />
            Perto do limite: restam {moeda(o.limite - o.gasto)}
          </>
        ) : (
          <>Restam {moeda(o.limite - o.gasto)}</>
        )}
      </p>
    </div>
  )
}
