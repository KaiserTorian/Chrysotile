package at.kaisertorian.chrysotile;

import at.kaisertorian.chrysotile.commands.DiscordLogging;
import at.kaisertorian.chrysotile.programs.LoggingEvents;
import discord4j.core.DiscordClient;
import discord4j.core.GatewayDiscordClient;
import discord4j.core.event.domain.lifecycle.ReadyEvent;

import java.io.IOException;

public class Chrysotile {

    private final DataBaseManager dataBaseManager;
    private final DiscordClient client;
    private final GatewayDiscordClient gateway;
    private final Utils utils = new Utils(this);

    public DataBaseManager getDataBaseManager(){
        return  dataBaseManager;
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
        String apiToken = new String(getClass().getResourceAsStream("/API_key.txt").readAllBytes());
        this.client = DiscordClient.create(apiToken);
        this.gateway = client.login().block();

        gateway.on(ReadyEvent.class).subscribe(readyEvent -> {
            System.out.println("Connected as " + readyEvent.getSelf().getUsername());
        });

        this.dataBaseManager = new DataBaseManager(this);
        new DiscordLogging(this);
        new LoggingEvents(this);

        gateway.onDisconnect().block();
    }


    public static void main(String[] args) throws IOException {
        new Chrysotile();
    }


}
