import { ArrowDown, ArrowUp } from '@phosphor-icons/react'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import {
  BarrasCategoria,
  GraficoAcumulado,
  GraficoEvolucao,
  MedidorOrcamento,
  TabelaEvolucao,
} from '../components/graficos'
import { Cabecalho, Esqueleto, Falha, SeletorMes, Vazio } from '../components/ui'
import { api, type Dashboard } from '../lib/api'
import { moeda, nomeDoMes, percentual, somarMeses } from '../lib/formato'
import { useMes } from '../lib/sessao'

function Bloco({ titulo, nota, children }: { titulo: string; nota?: string; children: ReactNode }) {
  return (
    <section className="grid content-start gap-4 border-t border-line pt-5">
      <div>
        <h2 className="text-sm font-semibold">{titulo}</h2>
        {nota && <p className="text-[13px] text-ink-2">{nota}</p>}
      </div>
      {children}
    </section>
  )
}

function Indicador({ rotulo, valor }: { rotulo: string; valor: string }) {
  return (
    <div className="flex items-baseline justify-between gap-4 py-3">
      <dt className="text-sm text-ink-2">{rotulo}</dt>
      <dd className="text-lg font-semibold">{valor}</dd>
    </div>
  )
}

function Carregando() {
  return (
    <div className="grid gap-8" aria-busy="true">
      <div className="grid gap-6 md:grid-cols-2">
        <Esqueleto className="h-32" />
        <Esqueleto className="h-32" />
      </div>
      <Esqueleto className="h-72" />
      <div className="grid gap-6 md:grid-cols-2">
        <Esqueleto className="h-56" />
        <Esqueleto className="h-56" />
      </div>
    </div>
  )
}

export function Painel() {
  const [mes] = useMes()
  const local = useLocation()
  const consulta = useQuery({
    queryKey: ['dashboard', mes],
    queryFn: () => api<Dashboard>(`/dashboard?mes=${mes}`),
    // Ao trocar de mês o painel anterior continua na tela, esmaecido, em vez de piscar um esqueleto.
    placeholderData: keepPreviousData,
  })
  const para = (pathname: string) => ({ pathname, search: local.search })

  return (
    <>
      <Cabecalho titulo="Painel">
        <SeletorMes />
      </Cabecalho>
      {consulta.isPending ? (
        <Carregando />
      ) : consulta.isError ? (
        <Falha erro={consulta.error} aoTentar={() => consulta.refetch()} />
      ) : (
        <Conteudo dados={consulta.data} mes={mes} esmaecido={consulta.isPlaceholderData} para={para} />
      )}
    </>
  )
}

function Conteudo({
  dados,
  mes,
  esmaecido,
  para,
}: {
  dados: Dashboard
  mes: string
  esmaecido: boolean
  para: (pathname: string) => { pathname: string; search: string }
}) {
  const { resumo, porCategoria, evolucao, orcamentos } = dados
  const semHistorico = evolucao.every((m) => m.receitas === 0 && m.despesas === 0)

  if (semHistorico) {
    return (
      <Vazio titulo="Ainda não há lançamentos">
        <p className="text-sm text-ink-2">Registre a primeira receita ou despesa para o painel ganhar números.</p>
        <Link to={para('/lancamentos')} className="text-sm font-medium underline underline-offset-4">
          Ir para os lançamentos
        </Link>
      </Vazio>
    )
  }

  const melhorou = resumo.variacao >= 0
  const Seta = melhorou ? ArrowUp : ArrowDown

  return (
    <div className={`grid gap-8 transition-opacity duration-150 ${esmaecido ? 'opacity-50' : ''}`}>
      <div className="grid gap-x-12 gap-y-6 md:grid-cols-[minmax(0,1.2fr)_minmax(0,1fr)] md:items-end">
        <div>
          <p className="text-sm text-ink-2">Saldo de {nomeDoMes(mes)}</p>
          <p data-testid="saldo" className="mt-1 text-5xl font-semibold tracking-tight">
            {moeda(resumo.saldo)}
          </p>
          <p
            className={`mt-3 flex flex-wrap items-center gap-1.5 text-sm ${melhorou ? 'text-good-text' : 'text-critical-text'}`}
          >
            <Seta size={16} weight="bold" aria-hidden />
            <span>
              {moeda(Math.abs(resumo.variacao))} {melhorou ? 'a mais' : 'a menos'}
              {resumo.variacaoPercentual !== null && ` (${percentual(Math.abs(resumo.variacaoPercentual))})`}
            </span>
            <span className="text-ink-2">que em {nomeDoMes(somarMeses(mes, -1))}</span>
          </p>
        </div>
        <dl className="divide-y divide-line border-y border-line">
          <Indicador rotulo="Receitas" valor={moeda(resumo.receitas)} />
          <Indicador rotulo="Despesas" valor={moeda(resumo.despesas)} />
          <Indicador
            rotulo="Taxa de poupança"
            valor={resumo.taxaPoupanca === null ? 'sem receita' : percentual(resumo.taxaPoupanca)}
          />
        </dl>
      </div>

      <div className="grid gap-8 lg:grid-cols-[minmax(0,3fr)_minmax(0,2fr)]">
        <Bloco titulo="Receitas e despesas" nota="Últimos 12 meses">
          <GraficoEvolucao dados={evolucao} />
        </Bloco>
        <Bloco titulo="Saldo acumulado" nota="Soma dos saldos mensais no período">
          <GraficoAcumulado dados={evolucao} />
        </Bloco>
      </div>
      <TabelaEvolucao dados={evolucao} />

      <div className="grid gap-8 md:grid-cols-2">
        <Bloco titulo="Para onde foi o dinheiro" nota={`Despesas de ${nomeDoMes(mes)} por categoria`}>
          {porCategoria.length ? (
            <BarrasCategoria itens={porCategoria} />
          ) : (
            <p className="text-sm text-ink-2">Nenhuma despesa neste mês.</p>
          )}
        </Bloco>
        <Bloco titulo="Orçamentos" nota="Limite de cada categoria contra o que já foi gasto">
          {orcamentos.length ? (
            <div className="grid gap-5">
              {orcamentos.map((o) => (
                <MedidorOrcamento key={o.id} orcamento={o} />
              ))}
            </div>
          ) : (
            <p className="text-sm text-ink-2">
              Nenhum limite definido para este mês.{' '}
              <Link to={para('/orcamentos')} className="font-medium text-ink underline underline-offset-4">
                Definir limites
              </Link>
            </p>
          )}
        </Bloco>
      </div>
    </div>
  )
}
