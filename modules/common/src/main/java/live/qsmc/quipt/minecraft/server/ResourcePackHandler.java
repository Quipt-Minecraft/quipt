package live.qsmc.quipt.minecraft.server;

import live.qsmc.quipt.core.QuiptIntegration;
import live.qsmc.quipt.core.server.QuiptServer;
import live.qsmc.quipt.minecraft.config.files.ResourceConfig;
import live.qsmc.quipt.core.server.QuiptServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;


public class ResourcePackHandler extends QuiptServlet {


    private final File pack;
    private final File repo;
    private final ResourceConfig packData;
    private final QuiptIntegration integration;

    private boolean serverStarted = false;
    private byte[] storedHash = new byte[0];

    public ResourcePackHandler(QuiptServer server, QuiptIntegration integration) {
        super(server);

        this.integration = integration;
        packData = integration.configs().config(ResourceConfig.class);
        pack = new File(integration.folder(), "resources/pack.zip");
        repo = new File(integration.folder(), "resources/repo/");
        if (!pack.getParentFile().isDirectory())
            integration.logger().log("Resource Server", pack.getParentFile().mkdirs() ? "Set up 'pack.zip' parents." : "Couldn't set up 'pack.zip' parents.");
        if (!repo.exists())
            integration.logger().log("Resource Server", repo.mkdirs() ? "Set up 'repo' directory." : "Couldn't set up 'repo' directory.");
        if (pack.exists()) {
            sync();
        }
    }

    public void start() {
        try {
            if (!pack.exists()) pack.createNewFile();
            MessageDigest digest = encrypt(pack.toPath());
            storedHash = digest.digest();
            serverStarted = true;
            sync();
        } catch (IOException | NoSuchAlgorithmException e) {
            integration.logger().error("Resource Server", "Error starting resource pack server", e);
        }
    }

    private MessageDigest encrypt(Path path) throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        try (InputStream in = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) > 0) {
                digest.update(buffer, 0, count);
            }
        }
        return digest;
    }

    public void sync() {
        integration.logger().log("Resource Server", "Syncing resource pack.");
        if (repo.exists() && new File(repo, ".git").exists()) updateRepo();
        else cloneRepo();
    }

    private void updateRepo() {
        integration.logger().log("Resource Server", "Updating resource pack.");
        try {
            Git git = Git.open(repo);
            git.pull().call();
            RevCommit commit = new RevWalk(git.getRepository()).parseCommit(git.getRepository().findRef("HEAD").getObjectId());
            git.close();

            zip(commit);
        } catch (GitAPIException | IOException e) {
            integration.logger().error("Resource Server", "There was an error updating the repo", e);
        }
    }

    private void cloneRepo() {
        if (!enabled()) return;
        integration.logger().log("Resource Server", "Cloning resource pack.");
        try {
            Git git = Git.cloneRepository().setURI(packData.repo_url).setDirectory(repo).setBranch(packData.repo_branch).call();

            integration.logger().log("Resource Server", "Cloned resource pack.");
            RevCommit commit = new RevWalk(git.getRepository()).parseCommit(git.getRepository().findRef("HEAD").getObjectId());
            git.close();
            zip(commit);
        } catch (GitAPIException e) {
            integration.logger().error("Resource Server", "Error cloning repository", e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void zip(RevCommit commit) {
        integration.logger().log("Resource Server", "Zipping resource pack.");
        try {
            zipFolder(repo.toPath(), pack.toPath());
            byte[] newHash = encrypt(pack.toPath()).digest();

            String newEncryptedHash = new String(newHash, StandardCharsets.UTF_8);

            String newCommitHash = commit.getId().getName();

            if(Arrays.equals(storedHash, newHash)){
                integration.logger().log("Resource Server", "Resource pack hash matches. Skipping update.");
                updateHashes(newHash, newCommitHash, newEncryptedHash);
                return;
            }

            if (newEncryptedHash.equals(packData.hashes.encrypted_zip_hash)) {
                integration.logger().log("Resource Server", "Resource pack hash matches. Skipping update.");
                updateHashes(newHash, newCommitHash, newEncryptedHash);
                return;
            }
            if (packData.hashes.commit_hash.equals(newCommitHash)) {
                integration.logger().log("Resource Server", "Commit hash match. Skipping update.");
                updateHashes(newHash, newCommitHash, newEncryptedHash);
                return;
            }
            updateHashes(newHash, newCommitHash, newEncryptedHash);
            packData.save();
            integration.logger().log("Resource Server", "Resource pack hash mismatch. Updating pack.");
            updatePack();
        } catch (IOException | NoSuchAlgorithmException e) {
            integration.logger().error("Resource Server", "Error zipping resource pack", e);
        }
    }

    private void updateHashes(byte[] newHash, String newCommitHash, String newEncryptedHash) {
        storedHash = newHash;
        packData.hashes.commit_hash = newCommitHash;
        packData.hashes.encrypted_zip_hash = newEncryptedHash;
    }

    public boolean enabled() {
        return !packData.repo_url.isEmpty();
    }

    public void setUrl(String url) {
        if (url.isEmpty()) return;
        if (!serverStarted) start();
        String oldUrl = packData.repo_url;
        if (!oldUrl.equals(url)) {
            integration.logger().log("Resource Server", "Resource pack URL changed. Updating pack.");
            try {
                Files.walk(repo.toPath()).sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
                cloneRepo();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        packData.repo_url = url;

    }

    public void updatePack() {
//        for (Player player : Bukkit.getOnlinePlayers()) {
//            Component msg = text("Resource pack updated. Click here to reload.").color(TextColor.color(0x49DFFF));
//            msg = msg.clickEvent(ClickEvent.clickEvent(ClickEvent.Action.RUN_COMMAND, "/resourcepack reload"));
//            player.sendMessage(msg);
//        }
    }

    public File pack() {
        return pack;
    }

//    public void setPack(Player player) throws IOException, NoSuchAlgorithmException {
//        if (!enabled()) return;
//        WebConfig webConfig = ConfigManager.getConfig(server().integration(), WebConfig.class);
//        String url = "http://" + webConfig.host + ":" + webConfig.port + "/resources/pack.zip";
//        MessageDigest digest = MessageDigest.getInstance("SHA-1");
//        try (InputStream in = Files.newInputStream(pack.toPath())) {
//            byte[] buffer = new byte[8192];
//            int count;
//            while ((count = in.read(buffer)) > 0) {
//                digest.update(buffer, 0, count);
//            }
//        }
//        byte[] newHash = digest.digest();
//        player.setResourcePack(url, newHash, text("This pack is required for the best experience on this server.", TextColor.color(0x22E3DF)));
//    }

    private void zipFolder(Path sourceFolderPath, Path zipPath) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
            Files.walk(sourceFolderPath).filter(path -> !Files.isDirectory(path)).forEach(path -> {
                ZipEntry zipEntry = new ZipEntry(sourceFolderPath.relativize(path).toString());
                try {
                    zos.putNextEntry(zipEntry);
                    Files.copy(path, zos);
                    zos.closeEntry();
                } catch (IOException e) {
                    System.err.println("Error zipping file: " + path + " - " + e.getMessage());
                }
            });
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        doGet(req, resp);
    }

    @Override
    public Object get(HttpServletRequest request, String responseType) {
        return null;
    }

    @Override
    public Object post(HttpServletRequest request, String responseType) {
        return null;
    }

    @Override
    public Object put(HttpServletRequest request, String responseType) {
        return null;
    }

    @Override
    public Object delete(HttpServletRequest request, String responseType) {
        return null;
    }

    @Override
    public Object patch(HttpServletRequest request, String responseType) {
        return null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {

        String uri = req.getRequestURI().toLowerCase();
        uri = uri.replaceFirst("/resources/", "");

        if (uri.equalsIgnoreCase("pack.zip")) {
//            resp.setContentType("application/zip");
//            resp.setHeader("Content-Disposition", "attachment; filename=\"" + packServer().pack().getName() + "\"");
            resp.setContentLengthLong(pack().length());

            try (FileInputStream fis = new FileInputStream(pack()); OutputStream os = resp.getOutputStream()) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
            }
        }
        if (uri.toLowerCase().startsWith("update")) {
            sync();
        }
    }


}