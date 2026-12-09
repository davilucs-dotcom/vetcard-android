# VetCard

Aplicativo Android nativo para controle de vacinação de cães e gatos, com funcionamento 100% offline-first.

Projeto desenvolvido para a 2ª avaliação da disciplina de Programação Móvel (IFPA Campus Tucuruí — Grupo 5).

## Funcionalidades

- **Semáforo Imunológico:** classificação automática das doses em **Em dia** (> 15 dias), **Reforço próximo** (até 15 dias) e **Atrasada**, com contadores na tela inicial e filtro direto na carteira.
- **Cadastro de Pets e Doses:** formulário com preenchimento assistido de pets já cadastrados e vacinas comuns (Antirrábica, V8, V10, V4, V5, Giárdia, Gripe Canina e Leishmaniose), além de cálculo automático de +1 ano para o próximo reforço.
- **Foto Opcional do Pet:** seleção pela galeria com correção automática de rotação EXIF, recorte centralizado (`256x256`) e exibição em avatar circular para facilitar a identificação visual (inclusive entre animais com o mesmo nome).
- **Modo Passaporte (PDF e Texto):** geração de passaporte sanitário em PDF de página única usando `PdfDocument` e compartilhamento via `FileProvider`, ou envio rápido em texto simples.
- **Selo Creche / Hotel:** verificação automática no passaporte indicando se as vacinas essenciais (Antirrábica e Polivalente) estão em dia.
- **Lembrete no Calendário:** criação de evento de reforço diretamente no aplicativo de calendário nativo do aparelho.

## Tecnologias e Restrições Técnicas

- **Linguagem:** Java 11 puro
- **Interface:** XML nativo com Material Design 3 (`NestedScrollView`, `MaterialCardView`, `TextInputLayout`, `ShapeableImageView`, `ListView` com `BaseAdapter`, `ChipGroup`, `DatePickerDialog`)
- **Persistência:** SQLite nativo (`SQLiteOpenHelper`, `ContentValues`, `Cursor` com `try-with-resources`, integridade referencial com `ON DELETE CASCADE` e migração incremental no `onUpgrade`)
- **Compatibilidade:** Android API 24 (Android 7.0) até API 36
- **Dependências externas:** nenhuma biblioteca de terceiros (sem Room, Retrofit, Gson ou Compose)

## Arquitetura do Projeto

O aplicativo é estruturado em **3 Activities** principais:

- `MainActivity`: painel inicial com o Semáforo Imunológico, card do próximo reforço e atalhos principais.
- `CadastroVacinaActivity`: cadastro e edição de pets/doses, seleção de foto opcional e agendamento no calendário.
- `CarteiraDigitalActivity`: listagem completa, busca por pet ou vacina, filtros por status, edição, exclusão e geração do Modo Passaporte.

### Organização de Pacotes (`com.example.vetcard`)

- `data/`: `VetCardContract`, `VetCardDbHelper`, `PetDao` e `VacinaDao`
- `model/`: `Pet`, `Vacina` e `VacinaResumo`
- `ui/`: `CadastroVacinaActivity`, `CarteiraDigitalActivity` e `VacinaAdapter`
- `util/`: `DateSemaforoUtils`, `PassaportePdfGenerator` e `PetFotoUtils`

## Como Executar

1. Clone o repositório:
   ```bash
   git clone [https://github.com/davilucs-dotcom/vetcard-android.git](https://github.com/davilucs-dotcom/vetcard-android.git)
