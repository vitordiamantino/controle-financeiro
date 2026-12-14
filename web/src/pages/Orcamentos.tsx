import { PencilSimple, Plus, Trash } from '@phosphor-icons/react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { MedidorOrcamento } from '../components/graficos'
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
import { api, type Categoria, ErroApi, type OrcamentoRealizado } from '../lib/api'
import { mascaraDoValor, mascaraMoeda, nomeDoMes, valorDaMascara } from '../lib/formato'
import { useMes } from '../lib/sessao'

export function Orcamentos() {
  const [mes] = useMes()
  const cliente = useQueryClient()
  const [formulario, setFormulario] = useState<{ aberto: boolean; chave: number; editando?: OrcamentoRealizado }>({
    aberto: false,
    chave: 0,
  })

  const categorias = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/categorias') })
  const lista = useQuery({
    queryKey: ['orcamentos', mes],
    queryFn: () => api<OrcamentoRealizado[]>(`/orcamentos?mes=${mes}`),
    placeholderData: keepPreviousData,
  })
  function atualizar() {
    cliente.invalidateQueries({ queryKey: ['orcamentos'] })
    cliente.invalidateQueries({ queryKey: ['dashboard'] })
  }
  const apagar = useMutation({
    mutationFn: (id: number) => api(`/orcamentos/${id}`, { metodo: 'DELETE' }),
    onSuccess: atualizar,
  })

  const abrir = (editando?: OrcamentoRealizado) =>
    setFormulario((atual) => ({ aberto: true, chave: atual.chave + 1, editando }))
  const fechar = () => setFormulario((atual) => ({ ...atual, aberto: false }))
  const despesas = categorias.data?.filter((c) => c.tipo === 'DESPESA') ?? []

  return (
    <>
      <Cabecalho titulo="Orçamentos">
        <SeletorMes />
        <Botao onClick={() => abrir()} disabled={despesas.length === 0}>
          <Plus size={16} weight="bold" aria-hidden /> Definir limite
        </Botao>
      </Cabecalho>

      {apagar.error && (
        <div className="mb-4">
          <Aviso>{apagar.error.message}</Aviso>
        </div>
      )}

      {lista.isPending ? (
        <div className="grid max-w-2xl gap-5" aria-busy="true">
          {[0, 1, 2].map((i) => (
            <Esqueleto key={i} className="h-16" />
          ))}
        </div>
      ) : lista.isError ? (
        <Falha erro={lista.error} aoTentar={() => lista.refetch()} />
      ) : lista.data.length === 0 ? (
        <Vazio titulo={`Nenhum limite em ${nomeDoMes(mes)}`}>
          <p className="text-sm text-ink-2">
            Defina quanto quer gastar em uma categoria e acompanhe aqui quanto já foi.
          </p>
        </Vazio>
      ) : (
        <ul
          className={`grid max-w-2xl gap-6 transition-opacity duration-150 ${lista.isPlaceholderData ? 'opacity-50' : ''}`}
        >
          {lista.data.map((o) => (
            <li key={o.id} className="grid grid-cols-[minmax(0,1fr)_auto] items-start gap-2">
              <MedidorOrcamento orcamento={o} />
              <span className="flex">
                <BotaoIcone rotulo={`Alterar limite de ${o.nome}`} onClick={() => abrir(o)}>
                  <PencilSimple size={17} aria-hidden />
                </BotaoIcone>
                <BotaoIcone rotulo={`Remover limite de ${o.nome}`} onClick={() => apagar.mutate(o.id)}>
                  <Trash size={17} aria-hidden />
                </BotaoIcone>
              </span>
            </li>
          ))}
        </ul>
      )}

      <Dialogo
        aberto={formulario.aberto}
        aoFechar={fechar}
        titulo={formulario.editando ? `Limite de ${formulario.editando.nome}` : 'Definir limite'}
      >
        <Formulario
          key={formulario.chave}
          categorias={despesas}
          editando={formulario.editando}
          mes={mes}
          aoSalvar={() => {
            atualizar()
            fechar()
          }}
          aoCancelar={fechar}
        />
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
  editando?: OrcamentoRealizado
  mes: string
  aoSalvar: () => void
  aoCancelar: () => void
}) {
  const [categoriaId, setCategoriaId] = useState(editando ? String(editando.categoriaId) : '')
  const [limite, setLimite] = useState(editando ? mascaraDoValor(editando.limite) : '')
  const salvar = useMutation({
    mutationFn: () =>
      api('/orcamentos', {
        metodo: 'PUT',
        corpo: {
          categoriaId: categoriaId ? Number(categoriaId) : null,
          mes,
          limite: limite ? valorDaMascara(limite) : null,
        },
      }),
    onSuccess: aoSalvar,
  })
  const campos = salvar.error instanceof ErroApi ? salvar.error.campos : {}

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    salvar.mutate()
  }

  return (
    <form onSubmit={enviar} className="grid gap-4" noValidate>
      <p className="text-sm text-ink-2">
        Vale para {nomeDoMes(mes)}. Se a categoria já tem limite neste mês, ele é substituído.
      </p>
      {!editando && (
        <Campo rotulo="Categoria de despesa" erro={campos.categoriaId}>
          <select className={entrada} value={categoriaId} onChange={(e) => setCategoriaId(e.target.value)}>
            <option value="">Escolha</option>
            {categorias.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nome}
              </option>
            ))}
          </select>
        </Campo>
      )}
      <Campo rotulo="Limite do mês (R$)" erro={campos.limite}>
        <input
          className={`${entrada} tabular-nums`}
          inputMode="numeric"
          placeholder="0,00"
          value={limite}
          onChange={(e) => setLimite(mascaraMoeda(e.target.value))}
        />
      </Campo>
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
