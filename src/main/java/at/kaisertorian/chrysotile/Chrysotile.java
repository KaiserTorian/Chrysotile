package at.kaisertorian.chrysotile;

import at.kaisertorian.chrysotile.commands.DebugCommands;
import at.kaisertorian.chrysotile.commands.DiscordLogging;
import at.kaisertorian.chrysotile.daos.GuildMemberDAO;
import at.kaisertorian.chrysotile.programs.LoggingEvents;
import discord4j.core.DiscordClient;
import discord4j.core.GatewayDiscordClient;
import discord4j.core.event.domain.lifecycle.ReadyEvent;
import discord4j.gateway.intent.Intent;
import discord4j.gateway.intent.IntentSet;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;

public class Chrysotile {

    private final DiscordClient client;
    private final GatewayDiscordClient gateway;
    private final Utils utils = new Utils();

    private final DataBaseManager dataBaseManager;
    private final GuildMemberManager guildMemberManager;

    public DataBaseManager getDataBaseManager(){
        return dataBaseManager;
    }

    public GuildMemberManager getGuildMemberManager() {
        return guildMemberManager;
    }

    public DiscordClient getClient() {
        return client;
    }

    public GatewayDiscordClient getGateway() {
        return gateway;
    }

    public Utils getUtils() {
        return utils;
    }


    @SuppressWarnings("resource")
    public Chrysotile() throws IOException {
        InputStream resourceAsStream = getClass().getResourceAsStream("/API_key.txt");
        if (resourceAsStream == null){
            throw new RuntimeException("APIKey missing");
        }

        String apiToken = new String(resourceAsStream.readAllBytes());
        this.client = DiscordClient.create(apiToken);
        this.gateway = client.gateway().setEnabledIntents(IntentSet.nonPrivileged().or(IntentSet.of(Intent.GUILD_MEMBERS))).login().block();

        if (gateway == null){
            throw new RuntimeException("Could not connect to gateway.");
        }

        gateway.on(ReadyEvent.class).subscribe(readyEvent -> {
            LoggerFactory.getLogger(getClass()).info("Connected as {}", readyEvent.getSelf().getUsername());
        });

        this.dataBaseManager = new DataBaseManager();
        this.guildMemberManager = new GuildMemberManager(this);

        new DiscordLogging(this);
        new LoggingEvents(this);
        new DebugCommands(this);

        gateway.onDisconnect().block();
    }


    static void main() throws IOException {
        new Chrysotile();
    }


}
