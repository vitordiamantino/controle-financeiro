const BRL = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const COMPACTO = new Intl.NumberFormat('pt-BR', { notation: 'compact', maximumFractionDigits: 1 })
const PERCENTUAL = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })

export function moeda(valor: number): string {
  return BRL.format(valor)
}

/** Rótulo curto de eixo: 2500 vira "2,5 mil". */
export function compacto(valor: number): string {
  return COMPACTO.format(valor)
}

export function percentual(valor: number): string {
  return `${PERCENTUAL.format(valor)}%`
}

/**
 * Máscara de moeda no estilo de app de banco: os dígitos entram pelos centavos.
 * "1" vira "0,01", "12345" vira "123,45". Aceita colar "R$ 1.234,56".
 */
export function mascaraMoeda(texto: string): string {
  const digitos = texto.replace(/\D/g, '').replace(/^0+/, '').slice(0, 14)
  if (!digitos) return ''
  const preenchido = digitos.padStart(3, '0')
  const inteiro = preenchido.slice(0, -2).replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  return `${inteiro},${preenchido.slice(-2)}`
}

/** O número que vai para a API. Passa por centavos inteiros para não herdar erro de ponto flutuante. */
export function valorDaMascara(texto: string): number {
  return Number(texto.replace(/\D/g, '') || '0') / 100
}

export function mascaraDoValor(valor: number): string {
  return mascaraMoeda(Math.round(valor * 100).toString())
}

/** Mês no formato da API e da URL: "2026-12". */
export function mesAtual(hoje = new Date()): string {
  return `${hoje.getFullYear()}-${String(hoje.getMonth() + 1).padStart(2, '0')}`
}

export function mesValido(mes: string | null): mes is string {
  return mes !== null && /^\d{4}-(0[1-9]|1[0-2])$/.test(mes)
}

export function somarMeses(mes: string, quantos: number): string {
  const [ano, numero] = mes.split('-').map(Number)
  return mesAtual(new Date(ano, numero - 1 + quantos, 1))
}

/** "2026-12" vira "dezembro de 2026". */
export function nomeDoMes(mes: string): string {
  const [ano, numero] = mes.split('-').map(Number)
  return new Date(ano, numero - 1, 1).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' })
}

/** "2026-12-01" vira "dez/26", para o eixo dos gráficos. */
export function mesCurto(data: string): string {
  const [ano, numero] = data.split('-').map(Number)
  const nome = new Date(ano, numero - 1, 1).toLocaleDateString('pt-BR', { month: 'short' }).replace('.', '')
  return `${nome}/${String(ano).slice(2)}`
}

/** "2026-12-05" vira "05/12/2026". Feito por texto, para o fuso do navegador não trocar o dia. */
export function dataBr(data: string): string {
  const [ano, mes, dia] = data.split('-')
  return `${dia}/${mes}/${ano}`
}

export function hojeIso(hoje = new Date()): string {
  return `${mesAtual(hoje)}-${String(hoje.getDate()).padStart(2, '0')}`
}
