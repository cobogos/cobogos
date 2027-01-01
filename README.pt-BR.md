# CobogOS

<img src="./brand/cover-readme.svg" alt="CobogOS" width="100%">

*Read this in [English](./README.md).*

O CobogOS é uma distribuição Android aberta em que o sistema inteiro, e não só a tela inicial, segue uma única linguagem visual: o **Brise**. Tela de bloqueio, notificações, Configurações, diálogos do sistema e os apps que vêm instalados fazem parte do mesmo sistema. Não é um launcher.

O Brise descende do Windows Phone 8.1 e do Windows 10 Mobile, modernizado: tipografia grande e leve, cor chapada, uma grade de tiles vivos e um movimento com ritmo próprio.

## Estado

O CobogOS está em desenvolvimento, e ainda não há versão para instalar.

- **[A Home](./home/README.md)** está escrita: a grade de tiles, a lista de apps, a Shelf, a multitarefa e a Personalização. Ela roda como um app comum no Android 12 ou mais novo, compilada deste repositório.
- **[O Relógio](./clock/README.md)** está escrito: alarmes, outras cidades, timer e cronômetro. É o primeiro dos quatro apps reescritos no Brise.
- **[A API de tiles](./tiles/README.md)** permite que qualquer app publique no próprio tile.
- **A imagem do sistema** está sendo montada para o emulador.
- Dá para ver tudo no [protótipo do Brise](./prototype/README.md): abra `prototype/index.html` no navegador e use as superfícies do sistema, com todos os valores vindo dos [Brise Tokens](./brise/tokens/README.md) de verdade.

Veja no [roadmap](./docs/roadmap.md) o que vem primeiro.

## A ideia

- **Imersão Completa.** Você nunca vê outro sistema por baixo. Uma tela do sistema fora do Brise é tratada como bug.
- **Leve e rápido.** O Windows Phone rodava liso em celulares modestos, e isso era parte do que ele era. Cada função é feita do jeito que menos custa ao celular, e é medida quando fica pronta.
- **Tiles vivos para todo app.** O sistema desenha todos os tiles. Um app pode publicar no próprio tile por uma API pública; para os que não publicam, o sistema monta o tile com o que o Android já expõe: notificações, o que está tocando e progresso ao vivo.
- **Do seu jeito, dentro de um intervalo desenhado.** Estilo de canto, cor de destaque, tema, densidade da grade e movimento são escolhas com poucos valores validados cada uma, de modo que nenhuma delas deixa o sistema feio ou ilegível. A transparência dos tiles é um controle deslizante, como era no Windows 10 Mobile. O estilo de canto chamado Classic não tem arredondamento nenhum, para quem quer exatamente como era.
- **Três botões embaixo.** Voltar, início e multitarefa vêm de fábrica, como era. Gestos são uma opção.
- **Aberto.** Apache 2.0, construído sobre o LineageOS, feito para rodar em muitos aparelhos e não em um só.

## O nome

Cobogó é um bloco vazado de construção que deixa a luz e o ar atravessarem a parede. Foi patenteado no Recife em 1929, e o nome junta as primeiras sílabas dos sobrenomes dos três criadores: Coimbra, Boeckmann e Góis. O plural, *cobogós*, já termina em "OS".

Brise vem do brise-soleil, o quebra-sol da arquitetura modernista. A versão 1.0 tem o codinome "Olinda": a Caixa d'Água de Olinda é citada como uma das primeiras obras feitas com cobogó.

## Limitações conhecidas

Ficam ditas de saída, para ninguém se surpreender.

- **Apps de banco e de pagamento podem não funcionar.** Alguns falham nas verificações de integridade do Google em qualquer aparelho com bootloader desbloqueado. O CobogOS não traz contorno para isso.
- **O seu aparelho precisa permitir.** Instalar qualquer sistema alternativo exige desbloquear o bootloader, e alguns fabricantes não permitem mais.
- **A primeira versão se atualiza à mão.** Cada imagem nova é gravada a partir de um computador.
- **Apps de terceiros mantêm a aparência deles.** O Brise cobre o sistema; nenhum sistema consegue redesenhar os apps dos outros.

## Documentação

A documentação técnica está em inglês.

| Documento | O que guarda |
|---|---|
| [Arquitetura](./docs/architecture.md) | Como o sistema é montado |
| [Repositórios e dependências](./docs/repositories.md) | O que é cada repositório, e como eles se conectam |
| [Como mudar algo](./docs/changing.md) | Qual arquivo guarda o quê, e o que rodar depois |
| [Compilando a imagem](./docs/building.md) | Do código a um CobogOS que liga, e o que a máquina precisa ter |
| [Instalando](./docs/installing/README.pt-BR.md) | O que já dá para instalar hoje, e uma página para cada celular |
| [Como a documentação é escrita](./docs/documentation.md) | Onde mora cada informação |
| [Brise](./docs/brise/README.md) | A linguagem visual, capítulo por capítulo |
| [Glossário](./CONTEXT.md) | O vocabulário do projeto |
| [Decisões](./docs/adr/) | As decisões com troca real, e o que foi rejeitado |
| [Roadmap](./docs/roadmap.md) | Os marcos até a 1.0 "Olinda" |
| [Adiado e fora do escopo](./docs/deferred.md) | O que não entra na primeira versão, e por quê |
| [Testes](./docs/testing.md) | Como o CobogOS é verificado |
| [Releases](./docs/releases.md) | Versões, codinomes, assinatura e atualizações |
| [Marca](./docs/brand.md) | Nomes, símbolo e assinatura |
| [Protótipo](./prototype/README.md) | O Brise no navegador, sobre os tokens de verdade |

## Como contribuir

Leia o [CONTRIBUTING.md](./CONTRIBUTING.md) e o [Código de Conduta](https://github.com/cobogos/.github/blob/main/CODE_OF_CONDUCT.md). Para relatar um problema de segurança, veja o [SECURITY.md](https://github.com/cobogos/.github/blob/main/SECURITY.md). As questões em aberto estão em [docs/decisions.md](./docs/decisions.md).

## Licença

O código é licenciado sob a [Apache License 2.0](./LICENSE). A documentação e a especificação do Brise são licenciadas sob a [Creative Commons Atribuição 4.0](https://creativecommons.org/licenses/by/4.0/deed.pt-br). O nome CobogOS e a sua marca seguem a [política de marca](./TRADEMARKS.md).

O CobogOS é um projeto independente. Não tem vínculo com a Microsoft, com o Google nem com o projeto LineageOS.
