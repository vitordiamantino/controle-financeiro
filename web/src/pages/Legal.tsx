import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { Marca } from '../App'

function Pagina({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <div className="mx-auto max-w-2xl px-5 py-10">
      <Link to="/" aria-label="Voltar ao Tostão">
        <Marca />
      </Link>
      <h1 className="mt-8 mb-6 text-2xl font-semibold tracking-tight">{titulo}</h1>
      <div className="grid gap-4 text-[15px] leading-relaxed text-ink-2 [&_a]:text-ink [&_a]:underline [&_a]:underline-offset-2 [&_h2]:mt-4 [&_h2]:text-base [&_h2]:font-semibold [&_h2]:text-ink">
        {children}
      </div>
      <p className="mt-10 text-[13px] text-ink-2">Última atualização: 13 de dezembro de 2026.</p>
    </div>
  )
}

const github = <a href="https://github.com/vitordiamantino">github.com/vitordiamantino</a>

export function Privacidade() {
  return (
    <Pagina titulo="Política de Privacidade">
      <p>
        O Tostão é um projeto de portfólio de Vitor Diamantino, sem fins comerciais. Ele existe para demonstrar um
        sistema de controle financeiro. Recomendamos usar dados fictícios.
      </p>
      <h2>O que é guardado</h2>
      <p>
        No cadastro: nome, e-mail e senha. A senha é guardada apenas como hash (BCrypt), nunca em texto. Durante o uso:
        as categorias, os lançamentos e os orçamentos que você digitar. A conta de demonstração não pede nenhum dado seu
        e é apagada em 24 horas.
      </p>
      <h2>Para que serve</h2>
      <p>
        Só para o aplicativo funcionar: identificar sua conta e mostrar seus números. Os dados não são vendidos,
        compartilhados nem usados em publicidade.
      </p>
      <h2>Cookies</h2>
      <p>
        Dois cookies essenciais: o da sessão, que mantém você conectado, e o de proteção contra CSRF. Não há cookies de
        publicidade nem de rastreamento.
      </p>
      <h2>Onde os dados ficam</h2>
      <p>
        A interface é servida pela Vercel, a API roda no Render e o banco PostgreSQL fica na Neon. Esses fornecedores
        processam os dados apenas para hospedar o serviço.
      </p>
      <h2>Seus direitos</h2>
      <p>
        Você pode apagar a conta e tudo o que há nela a qualquer momento, pelo link "Apagar minha conta" no rodapé do
        aplicativo. Para outras solicitações previstas na LGPD, fale com o autor em {github}.
      </p>
    </Pagina>
  )
}

export function Termos() {
  return (
    <Pagina titulo="Termos de uso">
      <p>
        O Tostão é um projeto de portfólio, oferecido gratuitamente e no estado em que se encontra, para demonstração.
      </p>
      <h2>Uso aceitável</h2>
      <p>
        Você pode criar uma conta e usar o aplicativo para testar o controle financeiro. Não é permitido tentar acessar
        dados de outras contas, automatizar a criação de contas, sobrecarregar o serviço nem usá-lo para atividade
        ilegal.
      </p>
      <h2>Sem garantias</h2>
      <p>
        O serviço roda em hospedagem gratuita: pode ficar lento, sair do ar ou ter os dados apagados sem aviso. Não use
        o Tostão como registro financeiro oficial nem como base para decisões financeiras. O autor não se responsabiliza
        por perdas decorrentes do uso.
      </p>
      <h2>Contas</h2>
      <p>
        Você é responsável por manter sua senha em segredo. Contas usadas de forma abusiva podem ser removidas. Contas
        de demonstração são apagadas automaticamente em 24 horas.
      </p>
      <h2>Código e contato</h2>
      <p>
        O código é aberto e está em {github}. Os termos podem mudar; a data da última atualização fica no fim desta
        página.
      </p>
    </Pagina>
  )
}
