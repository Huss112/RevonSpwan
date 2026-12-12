package me.revon.spwan;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;

final class Text {
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    static final String PREFIX = "&6&lʀᴇᴠᴏɴꜱᴘᴡᴀɴ &8» &7";

    /** Small caps; keeps &-color codes and {n} arguments unchanged. */
    static String sc(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '&' && i + 1 < s.length()) { out.append(ch).append(s.charAt(++i)); continue; }
            if (ch == '{') {
                int end = s.indexOf('}', i);
                if (end > i) { out.append(s, i, end + 1); i = end; continue; }
            }
            char low = Character.toLowerCase(ch);
            out.append(low >= 'a' && low <= 'z' ? SMALL.charAt(low - 'a') : ch);
        }
        return out.toString();
    }
    static Component c(String legacy) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(legacy)
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
    static void send(CommandSender to, String template, Object... args) {
        String s = sc(template);
        for (int i = 0; i < args.length; i++) s = s.replace("{" + i + "}", String.valueOf(args[i]));
        to.sendMessage(c(PREFIX + s));
    }
}
