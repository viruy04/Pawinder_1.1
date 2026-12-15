# Документация Pawinder — навигатор

Для тестировщика читать в таком порядке:

| № | Документ | Зачем |
|---|---|---|
| 1 | [release-notes.md](release-notes.md) | какая версия передаётся, что в неё входит |
| 2 | [environments.md](environments.md) | как подготовить стенд, тестовые пользователи и данные, имитация сбоев |
| 3 | [test-plan.md](test-plan.md) | область, стратегия, критерии, риски, матрица «требование → тесты» |
| 4 | [smoke-checklist.md](smoke-checklist.md) | быстрая проверка новой сборки |
| 5 | [test-cases.md](test-cases.md) | подробные ручные и API-кейсы |
| 6 | [api.md](api.md) | спецификация REST API |
| 7 | [known-issues.md](known-issues.md) | известные проблемы и ограничения (не заводить повторно) |
| 8 | [bug-report-template.md](bug-report-template.md) | как оформлять дефекты |

## Справочные документы по продукту

| Документ | Содержание |
|---|---|
| [requirements.md](requirements.md) | требования FR/NFR, открытые вопросы, статус реализации |
| [mvp.md](mvp.md), [examination.md](examination.md) | границы MVP, обследование предметной области |
| [db-schema.md](db-schema.md) | схема БД, словарь данных |
| [module-map.md](module-map.md), [complexity-profile.md](complexity-profile.md) | модули клиента, профиль сложности |
| [ADR-001.md](ADR-001.md), [ADR-002-feed-logic.md](ADR-002-feed-logic.md), [ADR-003-pz04-execution-experiments.md](ADR-003-pz04-execution-experiments.md) | архитектурные решения |
| [CR-001.md](CR-001.md), [pz04/defect-001.md](pz04/defect-001.md), [pz04/fault-injection-plan.md](pz04/fault-injection-plan.md) | запрос на изменение, дефект, внедрение отказов |
| [BUILD.md](BUILD.md), [toolchain.md](toolchain.md) | сборка клиента, инструменты |
| [development-process.md](development-process.md) | процесс разработки |
| [quality-gate.md](quality-gate.md) (v0), [QUALITY-GATE-v1.md](QUALITY-GATE-v1.md) | проверки перед слиянием |
| [test-data-and-security.md](test-data-and-security.md) | исходное состояние и ранние ограничения безопасности |
| [test-data/](test-data/) | скрипты тестовых пользователей и питомцев |

Серверная часть — отдельный репозиторий `pawinder_server` (README, `db/`, `docs/`). Часть документов продублирована в обоих репозиториях (`module-map.md`, `complexity-profile.md` и `QUALITY-GATE-v1.md` различаются: каждый описывает свою часть системы), поэтому при изменениях стоит обновлять обе копии.
