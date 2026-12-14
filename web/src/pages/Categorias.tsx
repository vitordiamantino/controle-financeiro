import { PencilSimple, Trash } from '@phosphor-icons/react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { type FormEvent, useState } from 'react'
import { Aviso, Botao, BotaoIcone, Cabecalho, Campo, Dialogo, Esqueleto, entrada, Falha } from '../components/ui'
import { api, type Categoria, ErroApi, type Tipo } from '../lib/api'

/** A mensagem do campo "nome" quando a API recusa o formulário; senão, a mensagem geral do erro. */
function erroDoNome(erro: Error | null): string | undefined {
  if (!erro) return undefined
  return erro instanceof ErroApi ? (erro.campos.nome ?? erro.message) : erro.message
}

export function Categorias() {
  const cliente = useQueryClient()
  const consulta = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/categorias') })
  const [nome, setNome] = useState('')
  const [tipo, setTipo] = useState<Tipo>('DESPESA')
  const [editando, setEditando] = useState<{ categoria: Categoria; nome: string } | null>(null)
  const [apagando, setApagando] = useState<Categoria | null>(null)

  // O nome da categoria aparece nos lançamentos e no painel, então tudo é recarregado.
  const recarregar = () => cliente.invalidateQueries()
  const criar = useMutation({
    mutationFn: () => api('/categorias', { metodo: 'POST', corpo: { nome, tipo } }),
    onSuccess: () => {
      recarregar()
      setNome('')
    },
  })
  const renomear = useMutation({
    mutationFn: (alvo: { categoria: Categoria; nome: string }) =>
      api(`/categorias/${alvo.categoria.id}`, { metodo: 'PUT', corpo: { nome: alvo.nome } }),
    onSuccess: () => {
      recarregar()
      setEditando(null)
    },
  })
  const apagar = useMutation({
    mutationFn: (id: number) => api(`/categorias/${id}`, { metodo: 'DELETE' }),
    onSuccess: () => {
      recarregar()
      setApagando(null)
    },
  })

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    criar.mutate()
  }

  return (
    <>
      <Cabecalho titulo="Categorias" />

      <form
        onSubmit={enviar}
        className="mb-8 grid max-w-xl gap-3 sm:grid-cols-[minmax(0,1fr)_150px_auto] sm:items-start"
        noValidate
      >
        <Campo rotulo="Nova categoria" erro={erroDoNome(criar.error)}>
          <input
            className={entrada}
            value={nome}
            onChange={(e) => setNome(e.target.value)}
            maxLength={60}
            placeholder="Ex.: Mercado"
          />
        </Campo>
        <Campo rotulo="Tipo">
          <select className={entrada} value={tipo} onChange={(e) => setTipo(e.target.value as Tipo)}>
            <option value="DESPESA">Despesa</option>
            <option value="RECEITA">Receita</option>
          </select>
        </Campo>
        <Botao type="submit" disabled={criar.isPending} className="sm:mt-[26px]">
          Adicionar
        </Botao>
      </form>

      {consulta.isPending ? (
        <div className="grid gap-8 md:grid-cols-2" aria-busy="true">
          <Esqueleto className="h-48" />
          <Esqueleto className="h-48" />
        </div>
      ) : consulta.isError ? (
        <Falha erro={consulta.error} aoTentar={() => consulta.refetch()} />
      ) : (
        <div className="grid gap-8 md:grid-cols-2">
          {(['DESPESA', 'RECEITA'] as const).map((grupo) => {
            const itens = consulta.data.filter((c) => c.tipo === grupo)
            return (
              <section key={grupo}>
                <h2 className="mb-2 text-sm font-semibold">{grupo === 'DESPESA' ? 'Despesas' : 'Receitas'}</h2>
                {itens.length === 0 ? (
                  <p className="border-t border-line pt-3 text-sm text-ink-2">Nenhuma categoria ainda.</p>
                ) : (
                  <ul className="divide-y divide-line border-y border-line">
                    {itens.map((c) => (
                      <li key={c.id} className="flex items-center justify-between gap-3 py-1.5 pl-1 text-sm">
                        <span className="truncate">{c.nome}</span>
                        <span className="flex">
                          <BotaoIcone
                            rotulo={`Renomear ${c.nome}`}
                            onClick={() => {
                              renomear.reset()
                              setEditando({ categoria: c, nome: c.nome })
                            }}
                          >
                            <PencilSimple size={17} aria-hidden />
                          </BotaoIcone>
                          <BotaoIcone
                            rotulo={`Apagar ${c.nome}`}
                            onClick={() => {
                              apagar.reset()
                              setApagando(c)
                            }}
                          >
                            <Trash size={17} aria-hidden />
                          </BotaoIcone>
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            )
          })}
        </div>
      )}

      <Dialogo aberto={editando !== null} aoFechar={() => setEditando(null)} titulo="Renomear categoria">
        <form
          className="grid gap-4"
          noValidate
          onSubmit={(evento) => {
            evento.preventDefault()
            if (editando) renomear.mutate(editando)
          }}
        >
          <Campo rotulo="Nome" erro={erroDoNome(renomear.error)}>
            <input
              className={entrada}
              value={editando?.nome ?? ''}
              onChange={(e) => editando && setEditando({ ...editando, nome: e.target.value })}
              maxLength={60}
            />
          </Campo>
          <div className="flex justify-end gap-2">
            <Botao variante="secundario" onClick={() => setEditando(null)}>
              Cancelar
            </Botao>
            <Botao type="submit" disabled={renomear.isPending}>
              Salvar
            </Botao>
          </div>
        </form>
      </Dialogo>

      <Dialogo aberto={apagando !== null} aoFechar={() => setApagando(null)} titulo="Apagar categoria?">
        <p className="text-sm text-ink-2">
          {apagando?.nome} sai da lista, junto com os limites de orçamento dela. Categoria com lançamentos não pode ser
          apagada.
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
