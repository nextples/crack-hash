# CrackHash

`CrackHash` - распределенная система подбора исходной строки по MD5-хэшу.

## Архитектура системы

![Архитектура системы](arch.png)

### Состав сервисов

- `manager` - внешний HTTP API, планирование задач, dispatch по worker-узлам, агрегация результатов.
- `worker` - внутренний HTTP API для приема задач, перебор комбинаций, callback в manager.
- `docker-compose.yml` - локальный стенд из 1 manager и 3 worker контейнеров.

### Ключевые архитектурные решения

- Поиск выполняется асинхронно.
- Manager хранит состояние запросов в памяти процесса.
- После перезапуска manager информация о ранее созданных запросах теряется.
- Пространство поиска строится по алфавиту для всех длин.
- Диапазоны раздаются worker-узлам как полуинтервалы `[startIndex, endIndex)`.
- Worker возвращает найденные строки списком; manager объединяет результаты всех задач без дубликатов.
- Если хотя бы одна задача завершилась ошибкой, итоговый статус запроса становится `ERROR`.

## Инструкция по запуску

### Требования

- JDK 17
- Docker и Docker Compose

### Запуск через Docker Compose

Из корня репозитория:

```bash
docker compose up --build
```

После старта:

- manager доступен на `http://localhost:8080`
- worker `worker1` проброшен на `http://localhost:8081`
- еще два worker работают внутри docker-сети и доступны manager по именам `worker2` и `worker3`

## API

### Публичный API manager

#### `POST /api/hash/crack`

Создает задачу на подбор строки по MD5-хэшу.

Request body:

```json
{
  "hash": "0cc175b9c0f1b6a831c399e269772661",
  "maxLength": 2
}
```

Поля:

- `hash` - MD5-хэш в hex-формате, ровно 32 символа.
- `maxLength` - максимальная длина перебираемой строки, положительное целое число.

Response `200 OK`:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4"
}
```

Пример запроса:

```bash
curl -X POST http://localhost:8080/api/hash/crack \
  -H "Content-Type: application/json" \
  -d "{\"hash\":\"0cc175b9c0f1b6a831c399e269772661\",\"maxLength\":2}"
```

Пример ошибки валидации `400 Bad Request`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "hash: hash must contain exactly 32 hexadecimal characters",
  "path": "/api/hash/crack"
}
```

#### `GET /api/hash/status?requestId=<uuid>`

Возвращает статус ранее созданного запроса.

Пример запроса:

```bash
curl "http://localhost:8080/api/hash/status?requestId=3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4"
```

Вариант ответа во время выполнения:

```json
{
  "status": "IN_PROGRESS",
  "progress": 66,
  "data": null
}
```

Вариант ответа после успешного завершения:

```json
{
  "status": "READY",
  "progress": 100,
  "data": ["a"]
}
```

Вариант ответа при частичной или полной ошибке:

```json
{
  "status": "ERROR",
  "progress": 100,
  "data": ["a"]
}
```

Особенности:

- `status` принимает значения `IN_PROGRESS`, `READY`, `ERROR`.
- `progress` - процент завершенных подзадач manager.
- `data` содержит найденные строки.
- При `IN_PROGRESS` поле `data` возвращается только если manager уже получил частичные совпадения, иначе `null`.
- При `ERROR` manager может вернуть частично найденные результаты, если часть worker-узлов успела завершиться успешно.

Если `requestId` не найден, manager возвращает `404 Not Found`.

### Внутренний API worker

#### `POST /internal/api/worker/hash/crack/task`

Request body:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "hash": "0cc175b9c0f1b6a831c399e269772661",
  "alphabet": "abcdefghijklmnopqrstuvwxyz0123456789",
  "maxLength": 2,
  "callbackUrl": "http://manager:8080/internal/api/manager/hash/crack/result",
  "startIndex": "0",
  "endIndex": "433"
}
```

Response `202 Accepted`:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "status": "ACCEPTED",
  "errorMessage": null
}
```

Swagger UI worker по умолчанию доступен по адресу:

- `http://localhost:8081/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8081/v3/api-docs`

### Callback API manager

#### `POST /internal/api/manager/hash/crack/result`

Успешный callback:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "status": "SUCCESS",
  "matches": ["a"],
  "errorMessage": null
}
```

Callback с ошибкой:

```json
{
  "requestId": "3b36dc1e-1b3b-4b56-b304-fb62c1b3f6e4",
  "taskId": "c0d7a5c8-b5f5-44a7-9f83-6e1244fcbf91",
  "status": "ERROR",
  "matches": [],
  "errorMessage": "Worker timeout"
}
```

Response manager: `202 Accepted`.

## Конфигурационные параметры

### Общие принципы

- Параметры задаются через Spring Boot properties и переменные окружения.
- Значения по умолчанию определены в `application.properties`.
- В `docker-compose.yml` часть параметров переопределяется через `environment`.

### Параметры manager

| Переменная окружения | Spring property | По умолчанию | Описание |
| --- | --- | --- | --- |
| `SERVER_PORT` | `server.port` | `8080` | HTTP-порт сервиса manager |
| `CRACKHASH_ALPHABET` | `crackhash.alphabet` | `abcdefghijklmnopqrstuvwxyz0123456789` | Алфавит, по которому строится пространство поиска |
| `MANAGER_CALLBACK_URL` | `crackhash.manager-callback-url` | `http://localhost:8080` | Базовый URL manager, который worker использует для callback |
| `WORKER_URLS` | `crackhash.worker.urls` | `http://worker1:8081,http://worker2:8081,http://worker3:8081` | Список worker URL через запятую |
| `WORKER_REQUEST_TIMEOUT_MS` | `crackhash.worker.request-timeout-ms` | `30000` | Таймаут HTTP-вызова manager -> worker в миллисекундах |

### Параметры worker

| Переменная окружения | Spring property | По умолчанию | Описание |
| --- | --- | --- | --- |
| `SERVER_PORT` | `server.port` | `8081` | HTTP-порт worker |
| `CRACKHASH_ALPHABET` | `crackhash.alphabet` | `abcdefghijklmnopqrstuvwxyz0123456789` | Алфавит по умолчанию, если он не передан в запросе задачи |
| `MANAGER_CALLBACK_TIMEOUT_MS` | `crackhash.manager-callback-timeout-ms` | `30000` | Таймаут HTTP callback worker -> manager в миллисекундах |
| `WORKER_POOL_SIZE` | `crackhash.pool-size` | `4` | Базовый размер пула потоков worker для фоновой обработки задач |
