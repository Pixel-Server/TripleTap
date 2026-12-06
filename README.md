# Tripple Tap

Fabric-Client-Mod für Minecraft **1.21.4**, die die Tripple-Tap-Crystal-Kombo mit einem Hotkey ausführt.

## Ablauf

1. Nächstes Ziel (bis 8 Blöcke) schlagen
2. Obsidian neben dem Ziel setzen
3. Crystal auf das Obsidian setzen und zerschlagen
4. Ziel in der Luft mit dem Totem schlagen
5. Wieder Obsidian setzen
6. Zweimal hintereinander Crystal setzen und zerschlagen

## Benutzung

- Jar aus den [Actions-Artefakten](../../actions) oder aus `build/libs` zusammen mit der [Fabric API](https://modrinth.com/mod/fabric-api) in `.minecraft/mods` legen.
- Hotkey: **R** (änderbar unter Steuerung → Tripple Tap). Nochmal drücken bricht die Kombo ab.
- Hotbar-Slots und Timing: `.minecraft/config/tripletap.properties`

| Option | Standard | Bedeutung |
|---|---|---|
| `slot_sword` | 1 | Schwert |
| `slot_crystal` | 5 | End-Crystals |
| `slot_obsidian` | 6 | Obsidian |
| `slot_totem` | 8 | Totem |
| `step_delay_ticks` | 1 | Pause zwischen Schritten (1 Tick = 50 ms) |
| `timeout_ticks` | 30 | Max. Wartezeit auf Server/Ziel in der Luft |

## Bauen

Java 21 und Gradle 8.11+:

```
gradle build
```

Die Jar liegt danach in `build/libs/`.

## Hinweis

Automatisierte Kämpfe sind auf den meisten Multiplayer-Servern verboten. Nur in Singleplayer oder auf Servern verwenden, die das erlauben. Nutzung auf eigene Verantwortung.

## Lizenz

MIT
