# VetCard

Aplicativo Android nativo para controle de vacinação e preventivos de cães e gatos, com funcionamento **100% offline-first**.

Projeto desenvolvido para a 2ª avaliação da disciplina de **Programação Móvel** (IFPA Campus Tucuruí — Grupo 5).

## Funcionalidades

- **Semáforo Imunológico:** classificação automática das doses ativas em **Em dia** (> 15 dias), **Reforço próximo** (0 a 15 dias) e **Atrasada** (< 0 dias), com contadores na tela inicial e filtro direto na carteira.
- **Cadastro de Pets e Doses:** formulário com seleção de pets já cadastrados ou inclusão rápida, peso opcional (`peso_kg`), código de microchip, `BottomSheetDialog` pesquisável com vacinas e preventivos comuns (*Antirrábica*, *V8*, *V10*, *V4*, *V5*, *Giárdia*, *Gripe Canina*, *Leishmaniose*, *Antipulgas / Carrapaticida* e *Vermífugo*) e sugestão dinâmica do intervalo de reforço (30 dias, 90 dias, 6 meses ou 1 ano).
- **Foto Opcional e Recorte Interativo:** seleção via Storage Access Framework (`OpenDocument`) com correção automática de rotação EXIF, recorte quadrado interativo com zoom por pinça, arraste e rotação de 90° (`FotoCropView`), salvamento em 256×256 na pasta privada do app, cache em memória (`LruCache`) e exibição em avatar circular.
- **Carteira Digital e Gestão Rápida:** navegação em **4 abas** (*Início*, *Carteira*, *Pets* e *Passaporte*) via `ViewFlipper` e `BottomNavigationView`, busca em tempo real por pet ou vacina, filtros combinados por categoria, status (incluindo *Histórico*) e pet (`ChipGroup` horizontal), botão flutuante (`+`), renovação em transação única (`Renovar hoje`, arquivando a dose anterior com `ativa = 0`), edição e exclusão.
- **Modo Passaporte (PDF e Texto):** geração de passaporte sanitário em PDF A4 multipágina usando `PdfDocument` nativo (com foto circular do pet, peso, tabelas separadas para vacinas e antiparasitários e espaço para carimbo/CRMV) compartilhado com segurança via `FileProvider`, além de compartilhamento rápido em texto simples.
- **Selo Creche / Hotel:** verificação automática nos cards, perfil do pet e passaporte indicando se as vacinas essenciais ativas (**Antirrábica** e **Polivalente** — V8/V10/V11 para cães ou V3/V4/V5 para gatos) estão em dia, explicando eventuais pendências.
- **Lembrete no Calendário e Notificações Locais:** criação de evento de reforço no calendário nativo (`CalendarContract`) e verificação diária offline via `AlarmManager` + `ReforcoAlarmReceiver` para notificar doses próximas ou atrasadas (compatível com `POST_NOTIFICATIONS` no Android 13+ e reagendamento após `BOOT_COMPLETED`).
- **Backup e Restauração Offline (`.json`):** exportação e importação local dos registros de pets e vacinas via Storage Access Framework (`CreateDocument` / `OpenDocument`), sem permissões de armazenamento e sem duplicar registros na restauração (não inclui arquivos de foto).

## Tecnologias e Restrições Técnicas

- **Linguagem:** Java 11 puro
- **Interface:** XML nativo com Material Design 3 (`ViewFlipper`, `BottomNavigationView`, `RecyclerView` com `VacinaAdapter`, `ConstraintLayout`, `NestedScrollView`, `MaterialCardView`, `TextInputLayout`, `ShapeableImageView`, `ChipGroup`, `BottomSheetDialog`, `DatePickerDialog`, `FloatingActionButton` e `FotoCropView`)
- **Persistência:** SQLite nativo (`vetcard.db`, `DATABASE_VERSION = 5`, `SQLiteOpenHelper` Singleton, `ContentValues`, `Cursor` com `try-with-resources`, queries parametrizadas com `JOIN`, índices, integridade referencial com `ON DELETE CASCADE`, transações em `renovarDose` e migração incremental `v1 → v5` no `onUpgrade`)
- **Compatibilidade:** Android API 24 (Android 7.0) até API 36 (Android 16)
- **Dependências:** apenas bibliotecas oficiais AndroidX/Material (`appcompat`, `material`, `activity-ktx`, `constraintlayout`) e JUnit/Espresso para testes (sem Room, Retrofit, Gson ou Compose)

## Arquitetura do Projeto

O aplicativo é estruturado em 3 Activities principais e 4 camadas de pacotes:

- **`MainActivity`:** orquestradora principal com `ViewFlipper` e `BottomNavigationView` controlando as 4 abas (*Início*, *Carteira*, *Pets* e *Passaporte*), execução assíncrona com `ExecutorService`, filtros da carteira, diálogo de pets com recorte de foto e menu de backup JSON.
- **`CadastroVacinaActivity`:** cadastro e edição de doses e pets, seletor pesquisável de vacinas, cálculo automático de reforço e agendamento no calendário.
- **`CarteiraDigitalActivity`:** Activity de compatibilidade/atalho que redireciona diretamente para a aba *Carteira* da `MainActivity`.

### Organização de Pacotes (`com.example.vetcard`)

- `model/`: `Pet`, `Vacina` e `VacinaResumo`
- `data/`: `VetCardContract`, `VetCardDbHelper`, `PetDao` e `VacinaDao`
- `util/`: `BackupJsonUtils`, `DateSemaforoUtils`, `PassaportePdfGenerator`, `PetFotoUtils`, `ReforcoAlarmReceiver` e `ReforcoNotificationHelper`
- `ui/`: `MainActivity`, `CadastroVacinaActivity`, `CarteiraDigitalActivity`, `VacinaAdapter` e `FotoCropView`

## Testes e Build

Para executar os 9 testes unitários em Java puro (`DateSemaforoUtilsTest`) e gerar o APK de debug:

```bash
./gradlew testDebugUnitTest assembleDebug




