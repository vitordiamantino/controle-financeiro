import { ArrowDown, ArrowUp, CaretLeft, CaretRight, PencilSimple, Plus, Trash } from '@phosphor-icons/react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import {
  Aviso,
  Botao,
  BotaoIcone,
  Cabecalho,
  Campo,
  Dialogo,
  Esqueleto,
  entrada,
  Falha,
  SeletorMes,
  Vazio,
} from '../components/ui'
import { api, type Categoria, ErroApi, type Lancamento, type Pagina, type Tipo } from '../lib/api'
import { dataBr, hojeIso, mascaraDoValor, mascaraMoeda, mesAtual, moeda, valorDaMascara } from '../lib/formato'
import { useMes } from '../lib/sessao'

const colunas = 'md:grid-cols-[104px_minmax(0,1fr)_180px_140px_76px]'

export function Lancamentos() {
  const [mes] = useMes()
  const local = useLocation()
  const cliente = useQueryClient()
  const [tipo, setTipo] = useState<Tipo | ''>('')
  const [categoriaId, setCategoriaId] = useState('')
  const [ordem, setOrdem] = useState<{ coluna: 'data' | 'valor'; direcao: 'asc' | 'desc' }>({
    coluna: 'data',
    direcao: 'desc',
  })
  const [pagina, setPagina] = useState(0)
  // `chave` troca a cada abertura, o que recria o formulário com os valores certos.
  const [formulario, setFormulario] = useState<{ aberto: boolean; chave: number; editando?: Lancamento }>({
    aberto: false,
    chave: 0,
  })
  const [apagando, setApagando] = useState<Lancamento | null>(null)

  const categorias = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/categorias') })
  const filtros = new URLSearchParams({
    mes,
    pagina: String(pagina),
    ordenar: ordem.coluna,
    direcao: ordem.direcao,
  })
  if (tipo) filtros.set('tipo', tipo)
  if (categoriaId) filtros.set('categoriaId', categoriaId)
  const lista = useQuery({
    queryKey: ['lancamentos', filtros.toString()],
    queryFn: () => api<Pagina<Lancamento>>(`/transacoes?${filtros}`),
    placeholderData: keepPreviousData,
  })

  // Um lançamento muda a lista, o painel e o gasto dos orçamentos.
  function atualizarTudo() {
    for (const chave of ['lancamentos', 'dashboard', 'orcamentos']) cliente.invalidateQueries({ queryKey: [chave] })
  }
  const apagar = useMutation({
    mutationFn: (id: number) => api(`/transacoes/${id}`, { metodo: 'DELETE' }),
    onSuccess: () => {
      atualizarTudo()
      setApagando(null)
    },
  })

  function filtrar(mudar: () => void) {
    mudar()
    setPagina(0)
  }
  function ordenarPor(coluna: 'data' | 'valor') {
    filtrar(() =>
      setOrdem((atual) => ({ coluna, direcao: atual.coluna === coluna && atual.direcao === 'desc' ? 'asc' : 'desc' })),
    )
  }
  function abrir(editando?: Lancamento) {
    setFormulario((atual) => ({ aberto: true, chave: atual.chave + 1, editando }))
  }
  const fechar = () => setFormulario((atual) => ({ ...atual, aberto: false }))

  const semCategorias = categorias.data?.length === 0
  const SetaOrdem = ordem.direcao === 'desc' ? ArrowDown : ArrowUp

  return (
    <>
      <Cabecalho titulo="Lançamentos">
        <SeletorMes />
        <Botao onClick={() => abrir()} disabled={!categorias.data || semCategorias}>
          <Plus size={16} weight="bold" aria-hidden /> Novo lançamento
        </Botao>
      </Cabecalho>

      <div className="mb-4 grid gap-3 sm:grid-cols-[220px_220px]">
        <select
          aria-label="Filtrar por tipo"
          className={entrada}
          value={tipo}
          onChange={(e) => filtrar(() => setTipo(e.target.value as Tipo | ''))}
        >
          <option value="">Receitas e despesas</option>
          <option value="RECEITA">Só receitas</option>
          <option value="DESPESA">Só despesas</option>
        </select>
        <select
          aria-label="Filtrar por categoria"
          className={entrada}
          value={categoriaId}
          onChange={(e) => filtrar(() => setCategoriaId(e.target.value))}
        >
          <option value="">Todas as categorias</option>
          {categorias.data?.map((c) => (
            <option key={c.id} value={c.id}>
              {c.nome}
            </option>
          ))}
        </select>
      </div>

      {semCategorias ? (
        <Vazio titulo="Crie uma categoria primeiro">
          <p className="text-sm text-ink-2">Todo lançamento pertence a uma categoria, como Salário ou Mercado.</p>
          <Link
            to={{ pathname: '/categorias', search: local.search }}
            className="text-sm font-medium underline underline-offset-4"
          >
            Ir para as categorias
          </Link>
        </Vazio>
      ) : lista.isPending ? (
        <div className="grid gap-2" aria-busy="true">
          {[0, 1, 2, 3, 4, 5].map((i) => (
            <Esqueleto key={i} className="h-11" />
          ))}
        </div>
      ) : lista.isError ? (
        <Falha erro={lista.error} aoTentar={() => lista.refetch()} />
      ) : lista.data.total === 0 ? (
        <Vazio titulo="Nenhum lançamento com estes filtros">
          <Botao variante="secundario" onClick={() => abrir()}>
            Registrar um lançamento
          </Botao>
        </Vazio>
      ) : (
        <div className={`transition-opacity duration-150 ${lista.isPlaceholderData ? 'opacity-50' : ''}`}>
          <div className={`hidden gap-4 px-1 pb-2 text-[13px] text-ink-2 md:grid ${colunas}`}>
            <button
              type="button"
              className="flex items-center gap-1 text-left hover:text-ink"
              onClick={() => ordenarPor('data')}
            >
              Data {ordem.coluna === 'data' && <SetaOrdem size={13} aria-hidden />}
            </button>
            <span>Descrição</span>
            <span>Categoria</span>
            <button
              type="button"
              className="flex items-center justify-end gap-1 hover:text-ink"
              onClick={() => ordenarPor('valor')}
            >
              Valor {ordem.coluna === 'valor' && <SetaOrdem size={13} aria-hidden />}
            </button>
            <span />
          </div>
          <ul className="divide-y divide-line border-y border-line">
            {lista.data.itens.map((l) => (
              <li
                key={l.id}
                className={`grid grid-cols-[minmax(0,1fr)_auto] items-center gap-x-4 px-1 py-2 text-sm md:py-1.5 ${colunas}`}
              >
                <span className="order-1 truncate font-medium md:order-2 md:font-normal">{l.descricao}</span>
                {/* O sinal diz se entrou ou saiu; a cor fica reservada para os gráficos. */}
                <span className="order-2 text-right font-medium tabular-nums md:order-4">
                  {l.categoria.tipo === 'RECEITA' ? '+' : '−'} {moeda(l.valor)}
                </span>
                {/* No celular, data e categoria ficam juntas na segunda linha; no desktop, cada uma vira uma coluna. */}
                <span className="order-3 flex min-w-0 gap-1.5 text-[13px] text-ink-2 md:contents">
                  <span className="tabular-nums md:order-1 md:text-sm md:text-ink">{dataBr(l.data)}</span>
                  <span className="md:hidden" aria-hidden>
                    ·
                  </span>
                  <span className="truncate md:order-3 md:text-sm">{l.categoria.nome}</span>
                </span>
                <span className="order-4 flex justify-end md:order-5">
                  <BotaoIcone rotulo={`Editar ${l.descricao}`} onClick={() => abrir(l)}>
                    <PencilSimple size={17} aria-hidden />
                  </BotaoIcone>
                  <BotaoIcone rotulo={`Apagar ${l.descricao}`} onClick={() => setApagando(l)}>
                    <Trash size={17} aria-hidden />
                  </BotaoIcone>
                </span>
              </li>
            ))}
          </ul>
          <div className="mt-3 flex items-center justify-between text-[13px] text-ink-2">
            <span>
              {lista.data.total} {lista.data.total === 1 ? 'lançamento' : 'lançamentos'}
            </span>
            {lista.data.totalPaginas > 1 && (
              <span className="flex items-center gap-1">
                <BotaoIcone rotulo="Página anterior" disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>
                  <CaretLeft size={16} aria-hidden />
                </BotaoIcone>
                Página {lista.data.pagina + 1} de {lista.data.totalPaginas}
                <BotaoIcone
                  rotulo="Próxima página"
                  disabled={pagina + 1 >= lista.data.totalPaginas}
                  onClick={() => setPagina(pagina + 1)}
                >
                  <CaretRight size={16} aria-hidden />
                </BotaoIcone>
              </span>
            )}
          </div>
        </div>
      )}

      <Dialogo
        aberto={formulario.aberto}
        aoFechar={fechar}
        titulo={formulario.editando ? 'Editar lançamento' : 'Novo lançamento'}
      >
        <Formulario
          key={formulario.chave}
          categorias={categorias.data ?? []}
          editando={formulario.editando}
          mes={mes}
          aoSalvar={() => {
            atualizarTudo()
            fechar()
          }}
          aoCancelar={fechar}
        />
      </Dialogo>

      <Dialogo aberto={apagando !== null} aoFechar={() => setApagando(null)} titulo="Apagar lançamento?">
        <p className="text-sm text-ink-2">
          {apagando && `${apagando.descricao}, ${moeda(apagando.valor)}, de ${dataBr(apagando.data)}. `}
          Não dá para desfazer.
        </p>
        {apagar.error && <Aviso>{apagar.error.message}</Aviso>}
        <div className="flex justify-end gap-2">
          <Botao variante="secundario" onClick={() => setApagando(null)}>
            Cancelar
          </Botao>
          <Botao variante="perigo" disabled={apagar.isPending} onClick={() => apagando && apagar.mutate(apagando.id)}>
            Apagar
          </Botao>
        </div>
      </Dialogo>
    </>
  )
}

function Formulario({
  categorias,
  editando,
  mes,
  aoSalvar,
  aoCancelar,
}: {
  categorias: Categoria[]
  editando?: Lancamento
  mes: string
  aoSalvar: () => void
  aoCancelar: () => void
}) {
  const [tipo, setTipo] = useState<Tipo>(editando?.categoria.tipo ?? 'DESPESA')
  const [categoriaId, setCategoriaId] = useState(editando ? String(editando.categoria.id) : '')
  const [valor, setValor] = useState(editando ? mascaraDoValor(editando.valor) : '')
  // Lançamento novo nasce hoje; se a tela está em outro mês, nasce no dia 1 daquele mês.
  const [data, setData] = useState(editando?.data ?? (mes === mesAtual() ? hojeIso() : `${mes}-01`))
  const [descricao, setDescricao] = useState(editando?.descricao ?? '')

  const salvar = useMutation({
    mutationFn: () =>
      api(editando ? `/transacoes/${editando.id}` : '/transacoes', {
        metodo: editando ? 'PUT' : 'POST',
        corpo: {
          categoriaId: categoriaId ? Number(categoriaId) : null,
          data: data || null,
          valor: valor ? valorDaMascara(valor) : null,
          descricao,
        },
      }),
    onSuccess: aoSalvar,
  })
  const campos = salvar.error instanceof ErroApi ? salvar.error.campos : {}
  const doTipo = categorias.filter((c) => c.tipo === tipo)

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    salvar.mutate()
  }

  return (
    <form onSubmit={enviar} className="grid gap-4" noValidate>
      <fieldset className="grid grid-cols-2 gap-1 rounded-lg bg-plane p-1 text-sm">
        <legend className="sr-only">Tipo</legend>
        {(['DESPESA', 'RECEITA'] as const).map((opcao) => (
          <label
            key={opcao}
            className={`grid h-8 cursor-pointer place-items-center rounded-md has-focus-visible:outline-2 has-focus-visible:outline-series-1 ${tipo === opcao ? 'bg-surface font-medium shadow-xs' : 'text-ink-2'}`}
          >
            <input
              type="radio"
              name="tipo"
              className="sr-only"
              checked={tipo === opcao}
              onChange={() => {
                setTipo(opcao)
                setCategoriaId('')
              }}
            />
            {opcao === 'DESPESA' ? 'Despesa' : 'Receita'}
          </label>
        ))}
      </fieldset>
      <Campo rotulo="Valor (R$)" erro={campos.valor}>
        <input
          className={`${entrada} tabular-nums`}
          inputMode="numeric"
          placeholder="0,00"
          value={valor}
          onChange={(e) => setValor(mascaraMoeda(e.target.value))}
        />
      </Campo>
      <Campo rotulo="Descrição" erro={campos.descricao}>
        <input className={entrada} value={descricao} onChange={(e) => setDescricao(e.target.value)} maxLength={140} />
      </Campo>
      <div className="grid gap-4 sm:grid-cols-2 sm:gap-3">
        <Campo rotulo="Categoria" erro={campos.categoriaId}>
          <select className={entrada} value={categoriaId} onChange={(e) => setCategoriaId(e.target.value)}>
            <option value="">Escolha</option>
            {doTipo.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
              </option>
            ))}
          </select>
        </Campo>
        <Campo rotulo="Data" erro={campos.data}>
          <input
            className={entrada}
            type="date"
            min="1900-01-01"
            max="2100-12-31"
            value={data}
            onChange={(e) => setData(e.target.value)}
          />
        </Campo>
      </div>
      {doTipo.length === 0 && (
        <p className="text-[13px] text-ink-2">
          Não há categoria de {tipo === 'DESPESA' ? 'despesa' : 'receita'}. Crie uma na seção Categorias.
        </p>
      )}
      {salvar.error && Object.keys(campos).length === 0 && <Aviso>{salvar.error.message}</Aviso>}
      <div className="flex justify-end gap-2">
        <Botao variante="secundario" onClick={aoCancelar}>
          Cancelar
        </Botao>
        <Botao type="submit" disabled={salvar.isPending}>
          Salvar
        </Botao>
      </div>
    </form>
  )
}
