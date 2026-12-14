import { ChartLineUp, Receipt, SignOut, Tag, Target } from '@phosphor-icons/react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { lazy, Suspense, useState } from 'react'
import { Link, Navigate, NavLink, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import { Aviso, Botao, BotaoIcone, Dialogo, Esqueleto, Falha } from './components/ui'
import { api } from './lib/api'
import { useUsuario } from './lib/sessao'
import { Categorias } from './pages/Categorias'
import { Entrar } from './pages/Entrar'
import { Lancamentos } from './pages/Lancamentos'
import { Privacidade, Termos } from './pages/Legal'

// As duas telas com gráficos carregam à parte: quem só abre a tela de entrada não baixa o Recharts.
const Painel = lazy(() => import('./pages/Painel').then((m) => ({ default: m.Painel })))
const Orcamentos = lazy(() => import('./pages/Orcamentos').then((m) => ({ default: m.Orcamentos })))

const SECOES = [
  { para: '/', rotulo: 'Painel', Icone: ChartLineUp },
  { para: '/lancamentos', rotulo: 'Lançamentos', Icone: Receipt },
  { para: '/orcamentos', rotulo: 'Orçamentos', Icone: Target },
  { para: '/categorias', rotulo: 'Categorias', Icone: Tag },
]

export function Marca() {
  return (
    <span className="flex items-center gap-2 text-base font-semibold tracking-tight">
      <img src="/favicon.svg" alt="" className="size-6" />
      Tostão
    </span>
  )
}

function Casca() {
  const { data: usuario, isPending, error, refetch } = useUsuario()
  const local = useLocation()
  const cliente = useQueryClient()
  const [apagando, setApagando] = useState(false)

  const sair = useMutation({
    mutationFn: () => api('/auth/logout', { metodo: 'POST' }),
    onSuccess: () => {
      cliente.clear()
      cliente.setQueryData(['me'], null)
    },
  })
  const apagarConta = useMutation({
    mutationFn: () => api('/auth/conta', { metodo: 'DELETE' }),
    onSuccess: () => {
      cliente.clear()
      cliente.setQueryData(['me'], null)
    },
  })

  if (isPending) {
    return (
      <div className="mx-auto grid max-w-5xl gap-4 p-8" aria-busy="true">
        <Esqueleto className="h-8 w-40" />
        <Esqueleto className="h-40" />
      </div>
    )
  }
  if (error) {
    return (
      <div className="mx-auto max-w-md p-8">
        <Falha erro={error} aoTentar={() => refetch()} />
      </div>
    )
  }
  if (!usuario) return <Navigate to="/entrar" replace />

  // O mês em foco acompanha a navegação entre as seções.
  const destino = (para: string) => ({ pathname: para, search: local.search })

  return (
    <div className="min-h-dvh md:grid md:grid-cols-[232px_minmax(0,1fr)]">
      <aside className="sticky top-0 hidden h-dvh flex-col gap-6 border-r border-line bg-plane p-4 md:flex">
        <div className="px-2 pt-1">
          <Marca />
        </div>
        <nav aria-label="Seções" className="grid gap-0.5">
          {SECOES.map(({ para, rotulo, Icone }) => (
            <NavLink
              key={para}
              to={destino(para)}
              end
              className={({ isActive }) =>
                `flex h-9 items-center gap-2.5 rounded-lg px-2 text-sm ${isActive ? 'bg-surface font-medium text-ink shadow-xs' : 'text-ink-2 hover:text-ink'}`
              }
            >
              <Icone size={18} aria-hidden />
              {rotulo}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto grid gap-2 border-t border-line pt-3">
          <p className="truncate px-2 text-sm font-medium">{usuario.nome}</p>
          <Botao variante="fantasma" className="justify-start px-2" onClick={() => sair.mutate()}>
            <SignOut size={18} aria-hidden /> Sair
          </Botao>
        </div>
      </aside>

      <div className="min-w-0">
        <header className="flex items-center justify-between border-b border-line px-4 py-2 md:hidden">
          <Marca />
          <BotaoIcone rotulo="Sair" onClick={() => sair.mutate()}>
            <SignOut size={18} aria-hidden />
          </BotaoIcone>
        </header>

        <main className="mx-auto max-w-5xl px-4 pt-6 pb-28 md:px-8 md:pb-10">
          {usuario.demo && (
            <p className="mb-6 rounded-lg bg-plane px-3 py-2 text-[13px] text-ink-2">
              Conta de demonstração com dados fictícios. Mexa à vontade: ela é apagada em 24 horas.
            </p>
          )}
          <Suspense fallback={<Esqueleto className="h-64" />}>
            <Outlet />
          </Suspense>
          <footer className="mt-12 flex flex-wrap gap-x-5 gap-y-2 border-t border-line pt-4 text-[13px] text-ink-2">
            <Link to="/privacidade" className="hover:text-ink">
              Privacidade
            </Link>
            <Link to="/termos" className="hover:text-ink">
              Termos de uso
            </Link>
            <a href="https://github.com/vitordiamantino/controle-financeiro" className="hover:text-ink">
              Código no GitHub
            </a>
            <button type="button" className="hover:text-ink" onClick={() => setApagando(true)}>
              Apagar minha conta
            </button>
          </footer>
        </main>

        <nav
          aria-label="Seções"
          className="fixed inset-x-0 bottom-0 grid grid-cols-4 border-t border-line bg-surface pb-[env(safe-area-inset-bottom)] md:hidden"
        >
          {SECOES.map(({ para, rotulo, Icone }) => (
            <NavLink
              key={para}
              to={destino(para)}
              end
              className={({ isActive }) =>
                `grid justify-items-center gap-0.5 py-2 text-[11px] ${isActive ? 'font-medium text-ink' : 'text-ink-2'}`
              }
            >
              {({ isActive }) => (
                <>
                  <Icone size={22} weight={isActive ? 'fill' : 'regular'} aria-hidden />
                  {rotulo}
                </>
              )}
            </NavLink>
          ))}
        </nav>
      </div>

      <Dialogo aberto={apagando} aoFechar={() => setApagando(false)} titulo="Apagar minha conta?">
        <p className="text-sm text-ink-2">
          Sua conta, suas categorias, seus lançamentos e seus orçamentos são apagados na hora. Não dá para desfazer.
        </p>
        {apagarConta.error && <Aviso>{apagarConta.error.message}</Aviso>}
        <div className="flex justify-end gap-2">
          <Botao variante="secundario" onClick={() => setApagando(false)}>
            Cancelar
          </Botao>
          <Botao variante="perigo" disabled={apagarConta.isPending} onClick={() => apagarConta.mutate()}>
            Apagar tudo
          </Botao>
        </div>
      </Dialogo>
    </div>
  )
}

function NaoEncontrada() {
  return (
    <div className="mx-auto grid max-w-md justify-items-start gap-4 p-8">
      <h1 className="text-xl font-semibold">Página não encontrada</h1>
      <Link to="/" className="text-sm underline underline-offset-4">
        Voltar ao painel
      </Link>
    </div>
  )
}

export function App() {
  return (
    <Routes>
      <Route path="/entrar" element={<Entrar />} />
      <Route path="/privacidade" element={<Privacidade />} />
      <Route path="/termos" element={<Termos />} />
      <Route element={<Casca />}>
        <Route index element={<Painel />} />
        <Route path="lancamentos" element={<Lancamentos />} />
        <Route path="orcamentos" element={<Orcamentos />} />
        <Route path="categorias" element={<Categorias />} />
      </Route>
      <Route path="*" element={<NaoEncontrada />} />
    </Routes>
  )
}
