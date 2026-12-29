package live.qsmc.quipt.tests;

import de.tr7zw.nbtapi.plugin.NBTAPI;
import live.qsmc.quipt.core.Quipt;
import live.qsmc.quipt.core.charity.el.ExtraLifePlatform;
import live.qsmc.quipt.core.charity.tiltify.TiltifyPlatform;
import live.qsmc.quipt.core.data.Metadata;
import live.qsmc.quipt.paper.QuiptPaper;
import live.qsmc.quipt.paper.api.players.PaperPlayer;
import live.qsmc.quipt.paper.api.players.PaperPlayers;
import live.qsmc.quipt.paper.assembler.AssemblerService;
import live.qsmc.quipt.tests.utils.QuiptPluginTest;
import live.qsmc.quipt.tests.utils.QuiptTestHarness;
import net.kyori.adventure.identity.Identity;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class PaperMockServerTest {

    private Server server;
    private QuiptPluginTest plugin;
    private NBTAPI nbtapi;

    private static final UUID uuid = UUID.fromString("c10946a5-3283-4ecd-9f64-77fc76ae577d");

    @BeforeEach
    public void setUp() {
        server = QuiptTestHarness.getOrCreateServer();
        plugin = QuiptTestHarness.loadAndEnable(QuiptPluginTest.class);
    }

    @AfterEach
    public void tearDown() {
        if (plugin != null && plugin.isEnabled()) {
            plugin.onDisable();
        }
    }






    @Test
    public void testAssemblerRenderer(){
//        AssemblerService.initialize(plugin);
//        AssemblerService.generate("lastlife:lastlife_dungeon", 25, 500);
    }
//
//    @Test
//    public void testServerAndPluginInitialization() {
//        assertNotNull(server, "Server should be initialized");
//        assertNotNull(plugin, "QuiptPluginTest should be loaded and enabled");
//        assertTrue(plugin.isEnabled(), "Plugin should be enabled through server lifecycle");
//        assertNotNull(plugin.integration(), "Integration should be registered on enable");
//        assertTrue(Quipt.INSTANCE.integration(plugin.integration().name()).isPresent(), "Quipt core should have registered the paper integration");
//
//        plugin.integration().players().save();
//    }
//
//    @Test
//    public void testPlayerLifecycleInServerEnvironment() {
//        Player player = mockPlayer();
//
//        PaperPlayers paperPlayers = plugin.integration().players();
//        PaperPlayer paperPlayer = paperPlayers.of(player);
//        assertNotNull(paperPlayer);
//        assertEquals(uuid, paperPlayer.uuid());
//    }
//    @Test
//    public void charityTests(){
//
//
//        ExtraLifePlatform extralife = Quipt.INSTANCE.charities().initialize(plugin.integration(), "extralife", ExtraLifePlatform.class);
//        TiltifyPlatform tiltify = Quipt.INSTANCE.charities().initialize(plugin.integration(), "tiltify", TiltifyPlatform.class);
//
//        extralife.config().save();
//        tiltify.config().save();
//    }
//
//    @Test
//    public void testPlayerMetadata(){
//        Player player = mockPlayer();
//        PaperPlayers paperPlayers = plugin.players();
//        PaperPlayer paperPlayer = paperPlayers.of(player);
//
//    }
//
//    private Player mockPlayer(){
//        Player player = mock(Player.class, withSettings().lenient());
//        when(player.getUniqueId()).thenReturn(uuid);
//        when(player.getName()).thenReturn("TestUser");
//        when(player.get(Identity.UUID)).thenReturn(Optional.of(uuid));
//        return player;
//    }
}
