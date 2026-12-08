package at.kaisertorian.chrysotile;

import discord4j.core.object.entity.User;
import discord4j.core.spec.EmbedCreateSpec;
import discord4j.rest.util.Color;

import java.time.Instant;

public class Utils {

    private final Chrysotile chrysotile;

    public Utils(Chrysotile chrysotile) {
        this.chrysotile = chrysotile;
    }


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


}
