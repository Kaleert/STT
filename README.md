# pro.kaleert.stt — Руководство по установке и настройке

Коротко: это локальный демон для диктовки (STT), который использует Cloudflare Workers AI. В этом README описаны требования, сборка, установка KDE‑шорткатов, запуск и отладка.

Внимание: на KDE/Wayland поведение глобальных шорткатов и эмуляции клавиш может отличаться от X11. Прочитайте раздел "Проблемы и ограничения".

---

## Требования

- Java 17+ (OpenJDK)
- Bash (для скриптов в репозитории)
- KDE Plasma (рекомендовано для удобной интеграции шорткатов) или другой DE
- Микрофон и доступ в интернет (для обращения к Cloudflare Workers AI)

Пример установки Java (Debian/Ubuntu):

```bash
sudo apt update
sudo apt install openjdk-17-jdk
java -version
```

---

## Быстрая установка и сборка

1. Перейдите в директорию проекта:

```bash
cd /home/kaleert/task/java-stt
```

2. Соберите приложение (создаст `build/app/java-stt.jar`):

```bash
./build-app.sh
```

3. Скрипт запуска `stt` в корне использует собранный jar. Проверьте, что `stt` исполняемый:

```bash
ls -l stt
```

---

## Конфигурация

Файл конфигурации: `~/.config/pro.kaleert.stt/config.properties`

Поля: `accountId`, `apiToken`, `hotkey`, `language`, `model`, `windowX`, `windowY`, `outputMode` и пр.

Пример изменения хоткея (Meta+H):

```bash
cp ~/.config/pro.kaleert.stt/config.properties ~/.config/pro.kaleert.stt/config.properties.bak
./stt config set hotkey "Meta+H"
# или вручную
sed -i 's/^hotkey=.*/hotkey=Meta+H/' ~/.config/pro.kaleert.stt/config.properties
```

Чтобы посмотреть текущую конфигурацию:

```bash
./stt config show
```

---

## Установка KDE‑шорткатов

Для KDE утилита создаёт `.desktop` файлы и прописывает шорткаты:

```bash
./stt install-kde-shortcuts
kbuildsycoca6
# Если доступно, перезапустить kglobalaccel:
kquitapp6 kglobalaccel || true
/usr/lib/kglobalacceld & disown || true
```

Если `kquitapp6` возвращает ошибку (UnknownObject), перезайдите в сессию KDE (logout/login) — обычно это применит изменения.

Проверить записи шорткатов:

```bash
grep -n "pro.kaleert.stt" ~/.config/kglobalshortcutsrc || true
```

---

## Запуск

Запустить демон вручную (в фоне):

```bash
./stt daemon >/tmp/stt-daemon.log 2>&1 & disown
```

Проверить процесс и логи:

```bash
pgrep -a -f 'pro.kaleert.stt.App daemon'
tail -n 200 /tmp/stt-daemon.log
```

Остановить демон (по PID):

```bash
pkill -f 'pro.kaleert.stt.App daemon' || true
```

---

## Автозапуск (systemd --user)

Создайте файл `~/.config/systemd/user/pro.kaleert.stt.service` со следующим содержимым:

```ini
[Unit]
Description=pro.kaleert.stt daemon

[Service]
ExecStart=/home/kaleert/task/java-stt/stt daemon
Restart=on-failure

[Install]
WantedBy=default.target
```

Активировать и запустить:

```bash
systemctl --user daemon-reload
systemctl --user enable --now pro.kaleert.stt.service
```

Просмотр логов systemd:

```bash
journalctl --user -u pro.kaleert.stt.service -f
```

Проверить, включён ли автозапуск (статус):

```bash
systemctl --user is-enabled pro.kaleert.stt.service
systemctl --user status pro.kaleert.stt.service --no-pager
```

Если `is-enabled` показывает `disabled` или юнита нет, повторите `systemctl --user enable --now pro.kaleert.stt.service`.


---

## Отладка и типичные проблемы

- Если при нажатии хоткея сначала выполняется действие приложения (например, поиск в VSCode), это означает, что локальный шорткат приложения срабатывает раньше глобального. Решения:
  - выбрать менее конфликтный хоткей (`Meta+H`/`Meta+Shift+H`) — рекомендованный быстрый путь;
  - переназначить конфликтный шорткат в проблемном приложении;
  - перезапустить KDE session (logout/login) после установки шорткатов.

- Если вставка текста не работает в Wayland‑native приложениях (особенно snap/flatpak):
  - попробуйте приложение из XWayland или запустите приложение в X11 сессии;
  - Robot/эмуляция клавиш ограничена в некоторых средах, это не баг STT.

- Проверка логов демона: `tail -n 200 /tmp/stt-daemon.log` — там появляются отладочные строки, ошибки запросов к Cloudflare и т.п.

- Если Cloudflare возвращает пустой результат — проверьте `accountId` и `apiToken` и посмотрите response snippet в логе.

---

## Разработка и код

- Основные файлы:
  - `src/main/java/pro/kaleert/stt/DaemonApp.java` — запуск демона и менеджер хоткатов;
  - `src/main/java/pro/kaleert/stt/GlobalHotkeyManager.java` — jnativehook слушатель;
  - `src/main/java/pro/kaleert/stt/FloatingWindow.java` — UI окна записи;
  - `src/main/java/pro/kaleert/stt/DictationController.java` — логика записи/распознавания/вставки;
  - `src/main/java/pro/kaleert/stt/CloudflareWorkersAiClient.java` — HTTP клиент к Workers AI.

---

## Восстановление

Восстановить предыдущую конфигурацию:

```bash
mv ~/.config/pro.kaleert.stt/config.properties.bak ~/.config/pro.kaleert.stt/config.properties
```

Откат к `Control+H` (если хотите вернуть старый хоткей):

```bash
./stt config set hotkey "Control+H"
./stt install-kde-shortcuts
kbuildsycoca6
```