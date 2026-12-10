# VetCard

Aplicativo Android nativo para controle de vacinação e preventivos de cães e gatos, com funcionamento 100% offline-first.

Projeto desenvolvido para a 2ª avaliação da disciplina de Programação Móvel (IFPA Campus Tucuruí — Grupo 5).

## Funcionalidades

- **Semáforo Imunológico:** classificação automática das doses em **Em dia** (`> 15 dias`), **Reforço próximo** (`até 15 dias`) e **Atrasada**, com contadores na tela inicial e filtro direto na carteira.
- **Cadastro de Pets e Doses:** formulário com preenchimento assistido de pets já cadastrados, peso opcional (`peso_kg`), código de chip/registro e vacinas/preventivos comuns (Antirrábica, V8, V10, V4, V5, Giárdia, Gripe Canina, Leishmaniose, Antipulgas / Carrapaticida e Vermífugo), com sugestão dinâmica do intervalo de reforço (**30 dias**, **90 dias**, **6 meses** ou **1 ano**).
- **Foto Opcional do Pet:** seleção via Storage Access Framework (`OpenDocument`) com correção automática de rotação EXIF, opção de girar 90°, recorte centralizado (`256x256`), cache em memória (`LruCache`) e exibição em avatar circular.
- **Carteira Digital e Gestão Rápida:** busca por pet ou vacina, filtros por status e por pet (`ChipGroup` horizontal), botão flutuante (`+`), menu de ações no card (`⋮`) com renovação rápida (**Renovar hoje**) e exclusão com remoção opcional de pet sem doses vinculadas.
- **Modo Passaporte (PDF e Texto):** geração de passaporte sanitário em PDF multipágina usando `PdfDocument` (com foto circular do pet no cabeçalho e peso) compartilhado via `FileProvider`, ou envio rápido em texto simples.
- **Selo Creche / Hotel:** verificação automática no passaporte indicando se as vacinas essenciais (Antirrábica e Polivalente) estão em dia.
- **Lembrete no Calendário e Notificações Locais:** criação de evento de reforço no calendário nativo (`CalendarContract`) e verificação diária offline via `AlarmManager` + `BroadcastReceiver` para notificar doses próximas ou atrasadas (compatível com `POST_NOTIFICATIONS` no Android 13+ e reagendamento após `BOOT_COMPLETED`).
- **Backup e Restauração Offline (`.json`):** exportação e importação local dos registros de pets e vacinas via Storage Access Framework (`CreateDocument` / `OpenDocument`), sem necessidade de permissões de armazenamento (não inclui arquivos de foto).

## Tecnologias e Restrições Técnicas

- **Linguagem:** Java 11 puro
- **Interface:** XML nativo com Material Design 3 (`ConstraintLayout`, `NestedScrollView`, `MaterialCardView`, `TextInputLayout`, `ShapeableImageView`, `ListView` com `BaseAdapter`, `ChipGroup`, `DatePickerDialog`, `MaterialAutoCompleteTextView`, `FloatingActionButton`)
- **Persistência:** SQLite nativo (`DATABASE_VERSION = 4`, `SQLiteOpenHelper`, `ContentValues`, `Cursor` com `try-with-resources`, queries parametrizadas, integridade referencial com `ON DELETE CASCADE` e migração incremental no `onUpgrade`)
- **Compatibilidade:** Android API 24 (Android 7.0) até API 36
- **Dependências externas:** nenhuma biblioteca de terceiros (sem Room, Retrofit, Gson ou Compose)

## Arquitetura do Projeto

O aplicativo é estruturado em **3 Activities** principais:

- `MainActivity`: painel inicial com o Semáforo Imunológico, card do próximo reforço, menu de backup/restauração em JSON e atalhos principais.
- `CadastroVacinaActivity`: cadastro e edição de pets/doses, peso opcional, seleção e rotação de foto e agendamento no calendário.
- `CarteiraDigitalActivity`: listagem completa, busca por pet ou vacina, filtros por status e por pet, renovação rápida, edição, exclusão e geração do Modo Passaporte.

### Organização de Pacotes (`com.example.vetcard`)

- `data/`: `VetCardContract`, `VetCardDbHelper`, `PetDao` e `VacinaDao`
- `model/`: `Pet`, `Vacina` e `VacinaResumo`
- `ui/`: `CadastroVacinaActivity`, `CarteiraDigitalActivity` e `VacinaAdapter`
- `util/`: `BackupJsonUtils`, `DateSemaforoUtils`, `PassaportePdfGenerator`, `PetFotoUtils`, `ReforcoAlarmReceiver` e `ReforcoNotificationHelper`

## Testes e Build

Para executar os testes unitários (`DateSemaforoUtilsTest`) e gerar o APK de debug:

```bash
./gradlew testDebugUnitTest assembleDebug
