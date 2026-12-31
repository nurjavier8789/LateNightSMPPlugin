package id.my.nurjavier1660.LNSMPPlugin;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import id.my.nurjavier1660.LNSMPPlugin.commands.BackCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.ChatCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.CustomCraftCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.DisposalCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.EnderChestCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.FlyCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.LocationCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.MailCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.PingCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.RoleCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.ShopCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.ShoutCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.SitCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.VanishCommand;
import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.BackManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.CountdownManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.DeathManager;
import id.my.nurjavier1660.LNSMPPlugin.commands._MainCommand;
import id.my.nurjavier1660.LNSMPPlugin.utils.PlaceholderUtil;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import id.my.nurjavier1660.LNSMPPlugin.listeners.BackListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.ChatListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.CustomCraftListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.RoleListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.ShopListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.SitListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.TabListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.TreeCapicatorListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.VanishListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.DeathListener;
import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.FlyManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.LocationManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager;
import id.my.nurjavier1660.LNSMPPlugin.listeners.ElytraListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.GrapplingHookListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.JoinQuitListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.LeafBroomListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.MailListener;
import id.my.nurjavier1660.LNSMPPlugin.managers.ScoreboardManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.ServerLinkManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.SitManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.TabManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.VanishManager;
import id.my.nurjavier1660.LNSMPPlugin.commands.economy.EcoCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.economy.PayCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.home.DelHomeCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.home.HomeCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.home.HomesCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.home.SetHomeCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpAcceptCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpDenyCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpToggleCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpaCancelCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpaCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.tpa.TpaHereCommand;
import id.my.nurjavier1660.LNSMPPlugin.listeners.ScoreboardListener;
import id.my.nurjavier1660.LNSMPPlugin.commands.economy.BalanceCommand;
import id.my.nurjavier1660.LNSMPPlugin.commands.economy.BalanceTopCommand;

public final class LNSMPPlugin extends JavaPlugin implements Listener {
    private RoleManager roleManager;
    private DeathManager deathManager;
    private EconomyManager economyManager;
    private PlaceholderUtil placeholderUtil;
    private ScoreboardManager scoreboardManager;
    private ServerLinkManager serverLinkManager;
    private TabManager tabManager;
    private LocationManager locationManager;
    private SpecialItemManager specialItemManager;
    private ChatChannelManager chatChannelManager;
    private CountdownManager countdownManager;
    private SitManager sitManager;
    private VanishManager vanishManager;
    private FlyManager flyManager;
    private HomeManager homeManager;
    private TpaManager tpaManager;
    private BackManager backManager;
    private MailManager mailManager;
    private _MainCommand mainCommand;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        tabManager = new TabManager(this);
        tabManager.start();

        this.countdownManager = new CountdownManager(this);
        this.countdownManager.startTask();
        
        this.roleManager = new RoleManager(this);
        this.deathManager = new DeathManager(this);
        this.economyManager = new EconomyManager(this);
        this.locationManager = new LocationManager(this);
        this.specialItemManager = new SpecialItemManager(this);
        this.chatChannelManager = new ChatChannelManager();
        this.sitManager = new SitManager();
        this.vanishManager = new VanishManager(this);
        this.flyManager = new FlyManager();
        this.homeManager = new HomeManager(this);
        this.tpaManager = new TpaManager(this, vanishManager);
        this.backManager = new BackManager();
        this.mailManager = new MailManager(this);
        
        this.serverLinkManager = new ServerLinkManager(this);
        this.serverLinkManager.loadLinks();
        
        this.placeholderUtil = new PlaceholderUtil(roleManager, deathManager, economyManager, countdownManager);

        this.scoreboardManager = new ScoreboardManager(this, placeholderUtil);
        this.scoreboardManager.start();
        
        CustomCraftListener customCraftListener = new CustomCraftListener(this, specialItemManager);
        ShopListener shopListener = new ShopListener(this, economyManager);
        ChatListener chatListener = new ChatListener(roleManager, chatChannelManager);
        
        this.mainCommand = new _MainCommand(this);

        getServer().getPluginManager().registerEvents(new RoleListener(roleManager), this);
        getServer().getPluginManager().registerEvents(chatListener, this);
        getServer().getPluginManager().registerEvents(new DeathListener(deathManager), this);
        getServer().getPluginManager().registerEvents(new ScoreboardListener(scoreboardManager), this);
        getServer().getPluginManager().registerEvents(shopListener, this);
        getServer().getPluginManager().registerEvents(new ElytraListener(this), this);
        getServer().getPluginManager().registerEvents(new TabListener(tabManager), this);
        getServer().getPluginManager().registerEvents(new JoinQuitListener(this, vanishManager, flyManager, tpaManager), this);
        getServer().getPluginManager().registerEvents(new TreeCapicatorListener(specialItemManager), this);
        getServer().getPluginManager().registerEvents(new GrapplingHookListener(specialItemManager), this);
        getServer().getPluginManager().registerEvents(new LeafBroomListener(specialItemManager), this);
        getServer().getPluginManager().registerEvents(customCraftListener, this);
        getServer().getPluginManager().registerEvents(new SitListener(sitManager), this);
        getServer().getPluginManager().registerEvents(new VanishListener(vanishManager), this);
        getServer().getPluginManager().registerEvents(new BackListener(backManager), this);
        getServer().getPluginManager().registerEvents(new MailListener(this, mailManager), this);
        
        registerCommand("ping", "Mengecek latensi koneksi", new PingCommand());
        registerCommand("role", "Mengelola role dan permission pemain", new RoleCommand(roleManager));
        registerCommand("balance", "Cek saldo", List.of("bal"), new BalanceCommand(economyManager));
        registerCommand("pay", "Transfer saldo ke pemain lain", new PayCommand(economyManager));
        registerCommand("eco", "Mengelola saldo pemain (Admin)", new EcoCommand(economyManager));
        registerCommand("baltop", "Menampilkan peringkat saldo pemain tertinggi", List.of("balancetop"), new BalanceTopCommand(economyManager));
        registerCommand("shop", "Membuat toko Chest Shop lewat command", new ShopCommand(shopListener));
        registerCommand("craft", "Membuka menu Custom Crafting", new CustomCraftCommand(customCraftListener));
        registerCommand("sit", "Duduk di lokasi saat ini", new SitCommand(sitManager));
        registerCommand("disposal", "Membuka tempat sampah untuk membuang item", List.of("trash", "bin"), new DisposalCommand());
        registerCommand("enderchest", "Membuka Ender Chest", List.of("ec", "echest"), new EnderChestCommand());
        registerCommand("vanish", "Menghilang dari pandangan pemain lain (Admin/Mod)", new VanishCommand(vanishManager));
        registerCommand("fly", "Mengaktifkan atau menonaktifkan mode terbang", new FlyCommand(flyManager));
        registerCommand("back", "Kembali ke lokasi sebelum teleport atau lokasi kematian terakhir", new BackCommand(backManager));
        registerCommand("mail", "Membuka kotak masuk mail", new MailCommand(this, mailManager));

        registerCommand("spawn", "Teleport ke titik spawn server", new LocationCommand(locationManager, "spawn"));
        registerCommand("setspawn", "Mengatur titik spawn server (Admin)", new LocationCommand(locationManager, "setspawn"));
        registerCommand("lobby", "Teleport ke lobby server", new LocationCommand(locationManager, "lobby"));
        registerCommand("setlobby", "Mengatur titik lobby server (Admin)", new LocationCommand(locationManager, "setlobby"));
        registerCommand("warp", "Teleport ke lokasi warp", new LocationCommand(locationManager, "warp"));
        registerCommand("setwarp", "Membuat atau memperbarui lokasi warp (Admin)", new LocationCommand(locationManager, "setwarp"));
        registerCommand("delwarp", "Menghapus lokasi warp (Admin)", new LocationCommand(locationManager, "delwarp"));
        registerCommand("warps", "Menampilkan daftar warp", new LocationCommand(locationManager, "warps"));

        registerCommand("sethome", "Menyimpan lokasi home", new SetHomeCommand(homeManager));
        registerCommand("home", "Teleport ke home", new HomeCommand(homeManager));
        registerCommand("homes", "Melihat daftar home", new HomesCommand(homeManager));
        registerCommand("delhome", "Menghapus home", new DelHomeCommand(homeManager));

        registerCommand("tpa", "Mengirim permintaan teleport ke pemain lain", new TpaCommand(tpaManager));
        registerCommand("tpahere", "Meminta pemain lain teleport ke lokasimu", new TpaHereCommand(tpaManager));
        registerCommand("tpaccept", "Menerima permintaan teleport", new TpAcceptCommand(tpaManager));
        registerCommand("tpdeny", "Menolak permintaan teleport", new TpDenyCommand(tpaManager));
        registerCommand("tpacancel", "Membatalkan permintaan teleport yang dikirim", new TpaCancelCommand(tpaManager));
        registerCommand("tptoggle", "Mengaktifkan/menonaktifkan permintaan TPA masuk", new TpToggleCommand(tpaManager));

        registerCommand("chat", "Mengganti channel chat atau mengirim pesan ke channel tertentu", new ChatCommand(chatChannelManager, chatListener));
        registerCommand("shout", "Mengirim pesan ke seluruh world", new ShoutCommand(chatListener));

        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(
                    this.mainCommand.buildBrigadier().build(),
                    "Perintah utama LNSMPP"
            );
        });
        
        getLogger().info("Late Night SMP Plugin is active!");
    }

    @Override
    public void onDisable() {
        if (backManager != null) {
            backManager.clearAll();
        }

        if (tpaManager != null) {
            tpaManager.clearAll();
        }

        if (vanishManager != null) {
            vanishManager.clearAll();
        }

        if (sitManager != null) {
            sitManager.clearAll();
        }

        if (mainCommand != null) {
            mainCommand.getRestartServerCommand().cancelTask();
        }

        if (tabManager != null) {
            tabManager.stop();
        }

        if (roleManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                roleManager.removePermissions(player);
            }
        }

        if (countdownManager != null) {
            countdownManager.stopTask();
        }

        getLogger().info("Late Night SMP Plugin is disabled!");
        getLogger().info("Have a nice day!");
    }

    public void reloadAll() {
        reloadConfig();

        if (countdownManager != null) {
            countdownManager.load();
        }

        if (locationManager != null) {
            locationManager.reload();
        }

        if (serverLinkManager != null) {
            serverLinkManager.loadLinks();
        }

        if (roleManager != null) {
            roleManager.reload();
        }

        if (scoreboardManager != null) {
            scoreboardManager.start();
        }

        if (deathManager != null) {
            deathManager.reload();
        }

        if (economyManager != null) {
            economyManager.reload();
        }

        if (tabManager != null) {
            tabManager.start();
        }
    }

    public CountdownManager getCountdownManager() {
        return countdownManager;
    }

    public SpecialItemManager getSpecialItemManager() {
        return specialItemManager;
    }

    public LocationManager getLocationManager() {
        return locationManager;
    }

    public RoleManager getRoleManager() {
        return roleManager;
    }

    public ServerLinkManager getServerLinkManager() {
        return serverLinkManager;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public TabManager getTabManager() {
        return tabManager;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }
}
