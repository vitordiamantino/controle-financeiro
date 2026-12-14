import { useQuery } from '@tanstack/react-query'
import { useSearchParams } from 'react-router-dom'
import { api, type Usuario } from './api'
import { mesAtual, mesValido } from './formato'

/** Quem está logado. `null` quer dizer "sem sessão", que é uma resposta válida, não um erro. */
export function useUsuario() {
  return useQuery({
    queryKey: ['me'],
    // Sem sessão a API responde 204 (sem corpo), e não 401, para o console do visitante ficar limpo.
    queryFn: async () => (await api<Usuario | undefined>('/auth/me')) ?? null,
    staleTime: Number.POSITIVE_INFINITY,
  })
}

/** O mês em foco mora na URL (?mes=2026-12): dá para voltar, recarregar e mandar o link. */
export function useMes(): [string, (mes: string) => void] {
  const [parametros, setParametros] = useSearchParams()
  const bruto = parametros.get('mes')
  const mes = mesValido(bruto) ? bruto : mesAtual()
  return [
    mes,
    (novo) =>
      setParametros(
        (atual) => {
          atual.set('mes', novo)
          return atual
        },
        { replace: true },
      ),
  ]
}
