package com.cynthistuff.util;

import com.cynthistuff.CynthiStuff;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

/** Textos de config.yml con codigos de color &. */
public final class Messages {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private final CynthiStuff plugin;

    public Messages(CynthiStuff plugin) {
        this.plugin = plugin;
    }

    /** Solo interpreta colores y formatos: no permite clics ni comandos ocultos. */
    public static Component color(String text) {
        return LEGACY.deserialize(text);
    }

    /** Texto para nombres y descripciones de objetos (sin la cursiva por defecto). */
    public static Component item(String text) {
        return color(text).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Devuelve mensajes.&lt;key&gt; sustituyendo pares {marcador, valor}. */
    public String raw(String key, String... replacements) {
        String text = plugin.getConfig().getString("mensajes." + key, key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return text;
    }

    public Component prefixed(String text) {
        return color(plugin.getConfig().getString("prefijo", "") + text);
    }

    public void send(CommandSender target, String key, String... replacements) {
        target.sendMessage(prefixed(raw(key, replacements)));
    }
}
