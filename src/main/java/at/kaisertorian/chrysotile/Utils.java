package at.kaisertorian.chrysotile;

import discord4j.core.object.entity.User;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.rest.util.Color;

import java.time.Duration;

public class Utils {

    public EmbedCreateSpec commandsEmbed(boolean success, String message){
        return EmbedCreateSpec.builder()
                .color(success ? Color.GREEN : Color.RED)
                .addField(success ? ":white_check_mark: Success" : ":x: Fail", message,false)
                .build();
    }


    public String capitalizeFirstLetter(String string){
        if (string.isEmpty()){
            return string;
        }
        return string.substring(0,1).toUpperCase() + string.substring(1);
    }


    public long getAccountAge(User user){
        return user.getId().getTimestamp().getEpochSecond();
    }

    public String formatDuration(Duration duration) {

        long seconds = duration.getSeconds();
        long years = seconds / (365 * 24 * 60 * 60);
        seconds %= (365 * 24 * 60 * 60);
        long months = seconds / (30 * 24 * 60 * 60);
        seconds %= (30 * 24 * 60 * 60);
        long days = seconds / (24 * 60 * 60);
        seconds %= (24 * 60 * 60);
        long hours = seconds / (60 * 60);
        seconds %= (60 * 60);
        long minutes = seconds / 60;
        seconds %= 60;

        String s = "";
        if (years > 0) {
            s += years + "y ";
        }
        if (months > 0) {
            s += months + "mo ";
        }
        if (days > 0) {
            s += days + "d ";
        }
        if (hours > 0) {
            s += hours + "h ";
        }
        if (minutes > 0) {
            s += minutes + "m ";
        }
        if (seconds > 0) {
            s += seconds + "s";
        }
        return s.trim();
    }
}
