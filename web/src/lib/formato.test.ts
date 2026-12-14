import { expect, test } from 'vitest'
import {
  dataBr,
  mascaraDoValor,
  mascaraMoeda,
  mesAtual,
  mesCurto,
  mesValido,
  nomeDoMes,
  somarMeses,
  valorDaMascara,
} from './formato'

test('a máscara de moeda preenche pelos centavos', () => {
  expect(mascaraMoeda('1')).toBe('0,01')
  expect(mascaraMoeda('12')).toBe('0,12')
  expect(mascaraMoeda('12345')).toBe('123,45')
  expect(mascaraMoeda('123456789')).toBe('1.234.567,89')
  expect(mascaraMoeda('R$ 1.234,56')).toBe('1.234,56')
  expect(mascaraMoeda('abc')).toBe('')
  expect(mascaraMoeda('000')).toBe('')
})

test('o valor enviado à API não carrega erro de ponto flutuante', () => {
  expect(valorDaMascara('0,10')).toBe(0.1)
  expect(valorDaMascara('1.234,56')).toBe(1234.56)
  expect(valorDaMascara('')).toBe(0)
  expect(JSON.stringify(valorDaMascara('89,90'))).toBe('89.9')
})

test('valor e máscara vão e voltam sem perder centavo', () => {
  for (const valor of [0.07, 0.1, 19.99, 1450, 4800.5, 1234567.89]) {
    expect(valorDaMascara(mascaraDoValor(valor))).toBe(valor)
  }
})

test('somar meses atravessa a virada de ano', () => {
  expect(somarMeses('2026-12', 1)).toBe('2027-01')
  expect(somarMeses('2026-01', -1)).toBe('2025-12')
  expect(somarMeses('2026-03', -14)).toBe('2025-01')
  expect(mesAtual(new Date(2026, 0, 31))).toBe('2026-01')
})

test('só aceita mês no formato AAAA-MM vindo da URL', () => {
  expect(mesValido('2026-12')).toBe(true)
  expect(mesValido('2026-13')).toBe(false)
  expect(mesValido('2026-1')).toBe(false)
  expect(mesValido("2026-12'; drop")).toBe(false)
  expect(mesValido(null)).toBe(false)
})

test('datas saem em português sem depender do fuso', () => {
  expect(nomeDoMes('2026-12')).toBe('dezembro de 2026')
  expect(mesCurto('2026-01-01')).toBe('jan/26')
  expect(dataBr('2026-12-05')).toBe('05/12/2026')
})
