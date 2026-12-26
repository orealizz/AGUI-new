package bench;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;
import su.funtime.agui.surface.SingleGUISurface;
import dev.by1337.bmenu.BMenu;
import java.lang.management.ManagementFactory;
import java.nio.file.*;
import java.util.*;

public class Compare extends JavaPlugin {
  int round, batch, acknowledgements;
  Player player;
  final List<String> rows = new ArrayList<>();
  final com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean)ManagementFactory.getThreadMXBean();
  public void onEnable() {
    new me.clip.placeholderapi.expansion.PlaceholderExpansion(){
      public String getIdentifier(){return "bench";}
      public String getAuthor(){return "benchmark";}
      public String getVersion(){return "1";}
      public boolean persist(){return true;}
      public String onRequest(OfflinePlayer p,String key){return p==null?"%bench_"+key+"%":key.equals("name")?p.getName():key.equals("value")?"100":null;}
    }.register();
    registerCommand("benchack", (source,args) -> acknowledgements++);
    registerCommand("runcompare", (source,args) -> {
      if (source.getSender() instanceof Player || fake != null) return;
      Player p = fakePlayer();
      player=p; round=0; batch=0; rows.clear();
      rows.add("round,engine,scenario,nanos,bytes,submit,click");
      Bukkit.getScheduler().runTaskTimer(this, task -> {
        try {
          if (round==20) {
            Files.write(getDataFolder().toPath().resolve("samples.csv"),rows);
            getLogger().info("COMPARE DONE "+rows.size()); cleanup(); task.cancel(); return;
          }
          boolean agui=(batch%2==0)==(round%2==0);
          boolean dynamic=batch>=2;
          for(int i=0;i<40;i++) measure(agui,dynamic,round>=10);
          if(++batch==4){batch=0;round++;}
        } catch(Throwable ex){getLogger().severe(ex.toString());ex.printStackTrace();cleanup();task.cancel();}
      },1,2);
    });
    getDataFolder().mkdirs();
  }
  net.minecraft.server.level.ServerPlayer fake;
  Player fakePlayer() {
    var craft=(org.bukkit.craftbukkit.CraftServer)Bukkit.getServer();
    var server=craft.getServer();
    var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Bench0");
    fake=new net.minecraft.server.level.ServerPlayer(server,server.overworld(),profile,net.minecraft.server.level.ClientInformation.createDefault());
    var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND) {
      @Override public boolean isConnected(){return true;}
      @Override public void send(net.minecraft.network.protocol.Packet<?> packet,io.netty.channel.ChannelFutureListener listener,boolean flush){}
      @Override public void flushChannel(){}
    };
    connection.channel=new io.netty.channel.embedded.EmbeddedChannel();
    connection.address=new java.net.InetSocketAddress("127.0.0.1",12345);
    fake.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(server,connection,fake,net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false));
    craft.getHandle().getPlayersByUUID().put(profile.id(),fake);
    return fake.getBukkitEntity();
  }
  void cleanup(){
    if(fake!=null){
      player.closeInventory();
      ((org.bukkit.craftbukkit.CraftServer)Bukkit.getServer()).getHandle().getPlayersByUUID().remove(fake.getUUID());
      fake=null;
    }
  }
  void measure(boolean agui,boolean dynamic,boolean record) {
    long tid=Thread.currentThread().threadId();
    long a=mx.getThreadAllocatedBytes(tid), t=System.nanoTime();
    if(agui){
      var menu=new SingleGUISurface(6,this){
        public void onUpdateNodes(){
          title(dynamic?"&6%bench_name%":"&6Benchmark");
          for(int slot=0;slot<54;slot++){
            final int s=slot;
            icon(slot,node->{
              node.type(Material.PAPER);
              node.name("&a"+(dynamic?"%bench_name%":"Item")+" "+s);
              node.lore("&7Line one","&7Line two","&7Line three",dynamic?"&e%bench_value%":"&e100");
              node.click(ctx->ctx.getPlayer().performCommand("benchack"));
            });
          }
        }
      };
      menu.open(player);
    }else BMenu.menuLoader().create("bench:"+(dynamic?"dynamic":"static"),player,null).open();
        long submit=System.nanoTime()-t;
    var inv=player.getOpenInventory().getTopInventory();
    while(inv.getItem(53)==null && System.nanoTime()-t<1_000_000_000L) Thread.onSpinWait();
    for(int s=0;s<54;s++) if(inv.getItem(s)==null || inv.getItem(s).getType()!=Material.PAPER) throw new IllegalStateException("missing "+s+" "+agui);
    long ns=System.nanoTime()-t, bytes=mx.getThreadAllocatedBytes(tid)-a;
    var serializer=net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();
    for(int s=0;s<54;s++){
      var meta=inv.getItem(s).getItemMeta();
      String name=serializer.serialize(meta.displayName());
      if(!name.equals((dynamic?"Bench0":"Item")+" "+s))throw new IllegalStateException("name "+agui+" "+name);
      var lore=meta.lore().stream().map(serializer::serialize).toList();
      if(!lore.equals(List.of("Line one","Line two","Line three","100")))throw new IllegalStateException("lore "+agui+" "+lore);
    }
    if(player.getOpenInventory().getTopInventory().getSize()!=54)throw new IllegalStateException("size");
    int prior=acknowledgements;
    var event=new org.bukkit.event.inventory.InventoryClickEvent(player.getOpenInventory(),org.bukkit.event.inventory.InventoryType.SlotType.CONTAINER,13,org.bukkit.event.inventory.ClickType.LEFT,org.bukkit.event.inventory.InventoryAction.PICKUP_ALL);
    long clickStart=System.nanoTime();
    Bukkit.getPluginManager().callEvent(event);
    long click=System.nanoTime()-clickStart;
    if(acknowledgements!=prior+1 || !event.isCancelled())throw new IllegalStateException("click "+agui+" ack "+(acknowledgements-prior));
    if(record)rows.add(round+","+(agui?"agui":"bmenu")+","+(dynamic?"dynamic":"static")+","+ns+","+bytes+","+submit+","+click);
    player.closeInventory();
  }
}
