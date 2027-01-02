# CobogOS

<img src="./brand/cover-readme.svg" alt="CobogOS" width="100%">

*Read this in [English](./README.md).*

**E se o Windows Phone fosse lançado hoje?**

O CobogOS é um sistema Android aberto, feito no Brasil, em que tudo segue uma única linguagem visual, o **Brise**: a tela inicial, e também as notificações, as Configurações, o teclado, os diálogos e os apps que vêm com ele. Não é um launcher, e não é um tema.

<img src="./brand/screens/system.webp" alt="Quatro telas do CobogOS: a Home com os tiles, a lista de apps, o Action Center e as Configurações" width="100%">

<sub>Fotografado no CobogOS rodando no emulador, em 1º de janeiro de 2027.</sub>

> [!NOTE]
> O CobogOS está sendo construído, e ainda não há versão para instalar. [Em que pé está](#em-que-pé-está) diz o que já ficou pronto.

## O nome

**Cobogó** é um bloco vazado de construção. Uma parede feita dele dá sombra e privacidade, e ainda deixa passar a luz e o vento. Foi patenteado no Recife em 1929, e o nome junta as primeiras sílabas dos sobrenomes dos três criadores: **Co**imbra, **Bo**eckmann e **Gó**is.

O plural é *cobogós*. O "OS" já estava lá.

Combina com um sistema feito de tiles: blocos simples, um ao lado do outro, que formam uma parede, e algo vivo por trás deles. A marca são três desses blocos. A cor de fábrica é a do barro queimado, e os papéis de parede são paredes de cobogó.

**Brise** vem do *brise-soleil*, o quebra-sol da arquitetura modernista. Cada versão leva o nome de algo brasileiro, e a 1.0 é **Olinda**: a Caixa d'Água de Olinda é citada como uma das primeiras obras feitas com cobogó.

## De onde vem

O Windows Phone fez uma coisa rara: não imitou ninguém. Tinha letras grandes e leves onde os outros tinham botões brilhantes, cor chapada antes de isso ser comum, e uma tela inicial que contava as coisas sem você abrir nada. E rodava liso em celulares modestos.

O CobogOS parte daí, do Windows Phone 8.1 e do Windows 10 Mobile, e pergunta o que ele seria agora. O que o tornava especial fica. O que envelheceu mal, ou confundia, é desenhado de novo. Nada foi copiado: todo ícone, som e imagem é original ou tem licença livre.

## O que ele tem de diferente

### Um sistema só, até o fundo

Quase todos mudam a tela inicial e deixam o resto. Aqui, uma tela do sistema que pareça de outro sistema é [um bug](./docs/brise/directives.md), e é corrigida como bug. Cada superfície é conferida no escuro e no claro, e nos três estilos de canto, antes de contar como pronta.

### Tiles vivos

Um tile mostra o que importa sem precisar abrir, e todo app tem o seu. Um app pode publicar no próprio tile por uma [API pública](./tiles/README.md). Para os que não publicam, o sistema monta o tile com o que o Android já sabe: notificações, o que está tocando e progresso.

Ponha cada um onde quiser, no tamanho que quiser. Os outros abrem espaço, e ninguém vai parar longe.

### Do seu jeito, e sempre bonito

<img src="./brand/screens/yours.webp" alt="O mesmo sistema com outra aparência: a Home em azul com cantos retos, as doze cores de destaque, e o Action Center e o Relógio no tema claro" width="100%">

<sub>O mesmo sistema em azul, sem arredondamento, e no tema claro.</sub>

Doze cores de destaque com nomes brasileiros, escuro ou claro, três estilos de canto, duas densidades de grade, o seu papel de parede atrás dos tiles ou dentro deles, e a transparência que você preferir. Toda combinação foi desenhada para ser legível. O estilo de canto chamado Classic não tem arredondamento nenhum, para quem quer como era.

### Leve e rápido, e medido

Entre os jeitos de construir algo, o CobogOS fica com o que menos custa ao celular. Quando uma função fica pronta, [o custo dela é medido](./docs/testing.md#the-performance-check) antes de começar a próxima, e os números ficam [escritos](./docs/next-steps.md), inclusive os ruins.

### Poucas palavras, ao alcance do polegar

O que se toca fica embaixo, perto do polegar. Os rótulos têm uma ou duas palavras. Voltar, início e multitarefa são três botões, como eram; gestos são uma opção.

### Aberto em tudo

O código é Apache 2.0, sobre o [LineageOS](https://lineageos.org). O design, [as decisões e o que foi rejeitado](./docs/adr/) e até as regras dos repositórios são públicos. Nenhum dado de uso é coletado.

## Em que pé está

| Parte | Estado |
|---|---|
| [Home](./home/README.md): tiles, lista de apps, busca, multitarefa, Personalização | Escrita. Também roda como um app comum no Android 12 ou mais novo |
| [Relógio](./clock/README.md): alarmes, cidades, timer, cronômetro | Escrito |
| [Telefone](./phone/README.md): ligações recentes, teclado, pessoas e a tela da ligação | Escrito |
| [Configurações](./settings/README.md) | Categorias, busca e Tela escritas. As outras configurações ainda abrem as telas do LineageOS |
| Action Center, barra de status, Configurações, teclado, primeira configuração | No Brise na imagem, com detalhes a corrigir |
| Configurações e Câmera, reescritos no Brise | Desenhados, e os próximos a escrever |
| [A imagem do sistema](./docs/building.md) | Inicia no emulador. Ainda não foi testada em um celular |

O [roadmap](./docs/roadmap.md) vai até a 1.0. Até lá, experimente o [protótipo](https://cobogos.org/prototype/) no navegador: ele tem as superfícies do sistema, com os mesmos [Brise Tokens](./brise/tokens/README.md).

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
