package com.example.loginplugin;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LoginPlugin extends JavaPlugin implements Listener {

    private static final String LOGIN_PERMISSION = "loginplugin.loggedin";
    
    private FileConfiguration passwordConfig;
    private File passwordFile;
    private Map<UUID, Boolean> loginStatus;
    private Map<UUID, String> lastPosition;
    private Map<UUID, PermissionAttachment> permissionAttachments;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        passwordFile = new File(getDataFolder(), "password.yml");
        if (!passwordFile.exists()) {
            passwordFile.getParentFile().mkdirs();
            try {
                passwordFile.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        passwordConfig = YamlConfiguration.loadConfiguration(passwordFile);
        
        loginStatus = new HashMap<>();
        lastPosition = new HashMap<>();
        permissionAttachments = new HashMap<>();
        
        getServer().getPluginManager().registerEvents(this, this);
        
        getLogger().info("LoginPluginV2 has been enabled!");
        getLogger().info("Anti-bypass protection activated!");
        getLogger().info("Login permission: " + LOGIN_PERMISSION);
    }

    @Override
    public void onDisable() {
        try {
            passwordConfig.save(passwordFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
        
        getLogger().info("LoginPluginV2 has been disabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (cmd.getName().equalsIgnoreCase("login") || cmd.getName().equalsIgnoreCase("l")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "只有玩家才能使用此命令！");
                return true;
            }
            
            Player player = (Player) sender;
            
            // 检查登录
            if (isLoggedIn(player.getUniqueId())) {
                player.sendMessage(ChatColor.GREEN + "您已经登录了！");
                return true;
            }
            
            // 检查参数
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "用法: /login [账号] [密码]");
                return true;
            }
            
            String username = args[0];
            String password = args[1];
            
            // 检查绑定
            if (isAccountBound(username) && !isAccountBoundToPlayer(username, player.getUniqueId())) {
                player.sendMessage(ChatColor.RED + "此账号已绑定到其他玩家！");
                player.sendMessage(ChatColor.YELLOW + "请先使用 /bind [账号] [密码] 将账号绑定到您的玩家ID。");
                return true;
            }
            
            // 验证账密
            if (verifyPassword(username, password)) {
                loginPlayer(player, username);
                return true;
            } else {
                player.sendMessage(ChatColor.RED + "账号或密码错误！");
                return true;
            }
        } else if (cmd.getName().equalsIgnoreCase("bind") || cmd.getName().equalsIgnoreCase("bd")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(ChatColor.RED + "只有玩家才能使用此命令！");
                return true;
            }
            
            Player player = (Player) sender;
            
            // 检查参数
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "用法: /bind [账号] [密码]");
                return true;
            }
            
            String username = args[0];
            String password = args[1];
            
            // 验证账密
            if (!verifyPassword(username, password)) {
                player.sendMessage(ChatColor.RED + "账号或密码错误！");
                return true;
            }
            
            // 检查绑定
            if (isAccountBound(username)) {
                if (isAccountBoundToPlayer(username, player.getUniqueId())) {
                    player.sendMessage(ChatColor.GREEN + "此账号已绑定到您的玩家ID！");
                } else {
                    player.sendMessage(ChatColor.RED + "此账号已绑定到其他玩家！");
                }
                return true;
            }
            
            // 绑定ID
            bindAccountToPlayer(username, player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "账号成功绑定到您的玩家ID！");
            player.sendMessage(ChatColor.GREEN + "您现在可以使用: /login " + username + " [密码] 登录。");
            
            return true;
        } else if (cmd.getName().equalsIgnoreCase("password")) {
            if (!(sender instanceof Player)) {
                if (args.length >= 4 && args[0].equalsIgnoreCase("add")) {
                    String username = args[1];
                    String password = args[2];
                    String confirmPassword = args[3];
                    
                    if (!password.equals(confirmPassword)) {
                        sender.sendMessage(ChatColor.RED + "两次输入的密码不一致！");
                        return true;
                    }
                    addAccount(username, password);
                    sender.sendMessage(ChatColor.GREEN + "账号添加成功！");
                    return true;
                } else {
                    sender.sendMessage(ChatColor.RED + "用法: /password add [账号] [密码] [确认密码]");
                    return true;
                }
            }
            Player player = (Player) sender;
            
            // 玩家
            if (args.length < 2) {
                player.sendMessage(ChatColor.RED + "用法: /password [新密码] [确认密码]");
                return true;
            }

            if (!isLoggedIn(player.getUniqueId())) {
                player.sendMessage(ChatColor.RED + "您必须先登录才能修改密码！");
                return true;
            }
            
            String newPassword = args[0];
            String confirmPassword = args[1];
            
            if (!newPassword.equals(confirmPassword)) {
                player.sendMessage(ChatColor.RED + "两次输入的密码不一致！");
                return true;
            }
            
            // 修改密码
            String username = getPlayerUsername(player.getUniqueId());
            if (username != null) {
                updatePassword(username, newPassword);
                player.sendMessage(ChatColor.GREEN + "密码修改成功！");
            } else {
                player.sendMessage(ChatColor.RED + "错误: 找不到您的账号！");
            }
            
            return true;
        }
        
        return false;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        
        loginStatus.put(uuid, false);
        
        // 保存玩家位置
        lastPosition.put(uuid, player.getLocation().getWorld().getName() + "," + 
                player.getLocation().getX() + "," + 
                player.getLocation().getY() + "," + 
                player.getLocation().getZ());
        
        // 检查是否有账号
        if (!hasAccount(player.getName())) {
            player.sendMessage(ChatColor.YELLOW + "您还没有账号。请联系管理员为您创建一个。");
        } else {
            player.sendMessage(ChatColor.YELLOW + "请使用: /login [账号] [密码] 登录。");
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        removeLoginPermission(player);

        loginStatus.remove(uuid);
        lastPosition.remove(uuid);
    }

    private void removeLoginPermission(Player player) {
        UUID uuid = player.getUniqueId();
        
        if (permissionAttachments.containsKey(uuid)) {
            PermissionAttachment attachment = permissionAttachments.remove(uuid);
            attachment.remove();
            getLogger().info("已移除 " + player.getName() + " 的登录权限");
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        
        if (!isLoggedIn(player.getUniqueId())) {
            if (event.getFrom().distance(event.getTo()) > 0.1) {
                event.setCancelled(true);
                player.sendMessage(ChatColor.RED + "请先登录！使用: /login [账号] [密码]");
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        
        if (!isLoggedIn(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "请先登录！使用: /login [账号] [密码]");
        }
    }

    @EventHandler
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String command = event.getMessage().toLowerCase();
        
        if (command.startsWith("/login") || command.startsWith("/l") || 
            command.startsWith("/password") || command.startsWith("/bind") || 
            command.startsWith("/bd")) {
            return;
        }
        
        if (command.startsWith("/server") || command.startsWith("/sv")) {
            if (!isLoggedIn(player.getUniqueId())) {
                event.setCancelled(true);
                player.sendMessage(ChatColor.RED + "请先登录再切换服务器！");
                getLogger().warning("拦截了未登录玩家 " + player.getName() + " 的服务器切换尝试");
                return;
            }
        }

        if (!isLoggedIn(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.RED + "请先登录！使用: /login [账号] [密码]");
        }
    }
    
    @EventHandler
    public void onWorldChanged(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();

        if (isProxyServer() && !isLoggedIn(player.getUniqueId())) {
            if (isLoginWorld(event.getFrom().getName()) && !isLoginWorld(player.getWorld().getName())) {
                getLogger().warning("发现未登录玩家 " + player.getName() + " 尝试切换世界，已踢出");
                player.kickPlayer("请先登录再切换服务器！");
            }
        }
    }

    private boolean isProxyServer() {

        return getServer().getOnlineMode() || 
               getServer().getPluginManager().isPluginEnabled("BungeeCord") || 
               getServer().getPluginManager().isPluginEnabled("Velocity");
    }
    
    private boolean isLoginWorld(String worldName) {
        return worldName.equalsIgnoreCase(getConfig().getString("login-world", "world"));
    }

    
    private boolean isLoggedIn(UUID uuid) {
        return loginStatus.containsKey(uuid) && loginStatus.get(uuid);
    }
    
    private boolean hasAccount(String username) {
        return passwordConfig.contains("accounts." + username);
    }
    
    private boolean verifyPassword(String username, String password) {
        if (!hasAccount(username)) {
            return false;
        }
        
        String storedHash = passwordConfig.getString("accounts." + username + ".password");
        return hashPassword(password).equals(storedHash);
    }
    
    private void loginPlayer(Player player, String username) {
        loginStatus.put(player.getUniqueId(), true);
        passwordConfig.set("accounts." + username + ".lastLogin", getCurrentTime());
        savePasswordConfig();
        
        grantLoginPermission(player);
        
        player.sendMessage(ChatColor.GREEN + "登录成功！欢迎回来，" + username + "！");
        getLogger().info(player.getName() + " 已成功登录账号 " + username);
    }

    private void grantLoginPermission(Player player) {
        UUID uuid = player.getUniqueId();
        
        if (permissionAttachments.containsKey(uuid)) {
            PermissionAttachment oldAttachment = permissionAttachments.remove(uuid);
            oldAttachment.remove();
        }
        

        PermissionAttachment attachment = player.addAttachment(this);
        attachment.setPermission(LOGIN_PERMISSION, true);
        permissionAttachments.put(uuid, attachment);
        
        getLogger().info("已授予 " + player.getName() + " 登录权限");
    }
    
    private void addAccount(String username, String password) {
        if (hasAccount(username)) {
            return;
        }
        
        passwordConfig.set("accounts." + username + ".password", hashPassword(password));
        passwordConfig.set("accounts." + username + ".lastLogin", getCurrentTime());

        passwordConfig.set("accounts." + username + ".bound", false);
        savePasswordConfig();
    }
    
    private boolean isAccountBound(String username) {
        if (!hasAccount(username)) {
            return false;
        }
        return passwordConfig.getBoolean("accounts." + username + ".bound", false);
    }
    
    private boolean isAccountBoundToPlayer(String username, UUID playerUUID) {
        if (!isAccountBound(username)) {
            return false;
        }
        String boundUUID = passwordConfig.getString("accounts." + username + ".playerUUID");
        return boundUUID != null && boundUUID.equals(playerUUID.toString());
    }
    
    private void bindAccountToPlayer(String username, UUID playerUUID) {
        if (!hasAccount(username)) {
            return;
        }
        passwordConfig.set("accounts." + username + ".bound", true);
        passwordConfig.set("accounts." + username + ".playerUUID", playerUUID.toString());
        passwordConfig.set("accounts." + username + ".playerName", getPlayerName(playerUUID));
        savePasswordConfig();
    }
    
    private String getPlayerName(UUID uuid) {
        Player player = getServer().getPlayer(uuid);
        return player != null ? player.getName() : "Unknown";
    }
    
    private void updatePassword(String username, String newPassword) {
        if (!hasAccount(username)) {
            return;
        }
        
        passwordConfig.set("accounts." + username + ".password", hashPassword(newPassword));
        savePasswordConfig();
    }
    
    private String getPlayerUsername(UUID uuid) {
        if (passwordConfig.contains("accounts")) {
            for (String username : passwordConfig.getConfigurationSection("accounts").getKeys(false)) {
                if (passwordConfig.contains("accounts." + username + ".lastLogin")) {
                    return username;
                }
            }
        }
        return null;
    }
    
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder hexString = new StringBuilder();
            
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return password; 
        }
    }
    
    private String getCurrentTime() {
        return java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
    
    private void savePasswordConfig() {
        try {
            passwordConfig.save(passwordFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    

    @Override
    public void saveDefaultConfig() {
        super.saveDefaultConfig();
        
        FileConfiguration config = getConfig();
        if (!config.contains("login-world")) {
            config.set("login-world", "world");
            saveConfig();
        }

        if (!config.contains("anti-bypass")) {
            config.set("anti-bypass.enabled", true);
            config.set("anti-bypass.block-server-command", true);
            config.set("anti-bypass.block-world-change", true);
            config.set("anti-bypass.login-permission", LOGIN_PERMISSION);
            saveConfig();
        }
    }
}