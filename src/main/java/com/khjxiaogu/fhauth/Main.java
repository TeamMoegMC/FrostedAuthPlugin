package com.khjxiaogu.fhauth;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.java.JavaPluginLoader;

import com.google.gson.JsonObject;
import com.nickuc.login.api.event.bukkit.auth.AuthenticateEvent;

public class Main extends JavaPlugin implements Listener {
	public static SecretKey currentKey;
	public static long timeout;
	public static final String HEADER="\uFF33\uFF51";
	public Main() {
	}

	public Main(JavaPluginLoader loader, PluginDescriptionFile description, File dataFolder, File file) {
		super(loader, description, dataFolder, file);

	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if(args.length>1) {
			Player p=Bukkit.getPlayer(args[1]);
			if(p==null){
				sender.sendMessage("§No such player online.");
				return false;
			}
			if(args[0].equals("auth")) {
				
				p.sendTitle(constructAuthMessage(p.getName()), null);
				sender.sendMessage("§aAuth player "+args[1]+" succeed.");
				return true;
			}else if(args[0].equals("back")) {
				p.sendTitle(constructBackMessage(), null);
				sender.sendMessage("§aSent back to player "+args[1]+" succeed.");
				return true;
			}
			 if(args.length>2) {
				if(args[0].equals("redirect")) {
					boolean temp=false;
					if(args.length>3&&args[3].equals("temp")) {
						temp=true;
					}
					p.sendTitle(constructRedirectMessage(args[2],temp), null);
					sender.sendMessage("§aAuth player "+args[1]+" succeed.");
					return true;
				}
			}
		}
		return super.onCommand(sender, command, label, args);
	}
	@EventHandler
	public void onLogin(AuthenticateEvent ple) {
		final Player p=ple.getPlayer();
		p.sendTitle(constructAuthMessage(p.getName()), null);
		Bukkit.getScheduler().runTaskLater(this, ()->{
			p.sendTitle(constructBackMessage(), null);
		},10);
	}
	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if(args.length==1) {
			return List.of("auth","back","redirect");
		}else if(args.length==2) {
			return Bukkit.getOnlinePlayers().stream().map(t->t.getName()).collect(Collectors.toList());
		}else if(args.length==4) {
			if(args[0].equals("redirect"))
				return List.of("temp");
		}
		return super.onTabComplete(sender, command, alias, args);
	}
	public static String constructAuthMessage(String name) {
		JsonObject info=new JsonObject();
		//pad head and end with random data to improve security
		info.addProperty("_ps", UUID.randomUUID().toString());
		
		info.addProperty("userName", name);
		info.addProperty("timeout", new Date().getTime()+timeout);
		info.addProperty("es_", UUID.randomUUID().toString());
		return HEADER+"\uFF00"+encode(info.toString());
	}
	public static String constructBackMessage() {
		return HEADER+"\uFF01";
	}
	public static String constructRedirectMessage(String ip,boolean temp) {
		return HEADER+(temp?"\uFF03":"\uFF02")+ip;
	}

	@Override
	public void onEnable() {
		this.saveDefaultConfig();
		
		timeout=this.getConfig().getLong("timeout");
		try {
			SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
			PBEKeySpec spec = new PBEKeySpec(this.getConfig().getString("key").toCharArray(), "Frostedheart".getBytes(StandardCharsets.UTF_8), 65536, 256);
			SecretKey tmp = factory.generateSecret(spec);
			currentKey = new SecretKeySpec(tmp.getEncoded(), "AES");
		}catch(Exception ex) {
			throw new RuntimeException(ex);
		}
		super.onEnable();
		Bukkit.getScheduler().runTaskTimer(this, ()->{
			for(Player p:Bukkit.getOnlinePlayers()) {
				p.sendTitle(constructAuthMessage(p.getName()), null);
			}
		}, 40, timeout/2);
		Bukkit.getPluginManager().registerEvents(this, this);
	}
	public static String encode(String data) {
		try {
			Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
			cipher.init(Cipher.ENCRYPT_MODE, currentKey,new IvParameterSpec(new byte[cipher.getBlockSize()]));
			return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception ex) {
			ex.printStackTrace();
			return null;
		}
	}
	public static String decode(String data) {
		try {
			Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
			cipher.init(Cipher.DECRYPT_MODE, currentKey,new IvParameterSpec(new byte[cipher.getBlockSize()]));
			return new String(cipher.doFinal(Base64.getDecoder().decode(data)), StandardCharsets.UTF_8);
		} catch (Exception ex) {
			ex.printStackTrace();
			return null;
		}
	}

}
