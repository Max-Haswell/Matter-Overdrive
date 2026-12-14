package matteroverdrive.network.packet.client;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import matteroverdrive.Reference;
import matteroverdrive.client.render.RenderParticlesHandler;
import matteroverdrive.fx.AndroidTeleportParticle;
import matteroverdrive.fx.PylonLightningBeam;
import matteroverdrive.fx.ShockwaveParticle;
import matteroverdrive.network.packet.PacketAbstract;
import matteroverdrive.proxy.ClientProxy;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

public class PacketSpawnParticle extends PacketAbstract {
    String particleType;
    double x, y, z;
    int count;
    int blending;
    float size;
    double endX, endY, endZ;
    boolean hasEndpoint;

    public PacketSpawnParticle() {

    }

    public PacketSpawnParticle(String particleType, double x, double y, double z, int count, int blending) {
        this(particleType, x, y, z, count, blending, 0);
    }

    public PacketSpawnParticle(String particleType, double x, double y, double z, int count, int blending, float size) {
        this.particleType = particleType;
        this.x = x;
        this.y = y;
        this.z = z;
        this.count = count;
        this.blending = blending;
        this.size = size;
    }

    public PacketSpawnParticle(String particleType, double x, double y, double z,
                               double endX, double endY, double endZ) {
        this(particleType, x, y, z, 1, 0, 0.0F);
        this.endX = endX;
        this.endY = endY;
        this.endZ = endZ;
        this.hasEndpoint = true;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        particleType = ByteBufUtils.readUTF8String(buf);
        x = buf.readDouble();
        y = buf.readDouble();
        z = buf.readDouble();
        count = buf.readInt();
        blending = buf.readByte();
        size = buf.readFloat();
        hasEndpoint = false;
        if (particleType.equalsIgnoreCase("pylon_lightning") && buf.readableBytes() >= 24) {
            endX = buf.readDouble();
            endY = buf.readDouble();
            endZ = buf.readDouble();
            hasEndpoint = true;
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, particleType);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeInt(count);
        buf.writeByte(blending);
        buf.writeFloat(size);
        if (hasEndpoint) {
            buf.writeDouble(endX);
            buf.writeDouble(endY);
            buf.writeDouble(endZ);
        }
    }

    public static class ClientHandler extends AbstractClientPacketHandler<PacketSpawnParticle> {
        @Override
        public IMessage handleClientMessage(EntityPlayer player, PacketSpawnParticle message, MessageContext ctx) {
            spawnParticle(player.worldObj, message);
            return null;
        }

        @SideOnly(Side.CLIENT)
        public void spawnParticle(World world, PacketSpawnParticle message) {
            if (message.particleType.equalsIgnoreCase("pylon_lightning")) {
                if (!message.hasEndpoint || ClientProxy.renderHandler == null) {
                    return;
                }
                RenderParticlesHandler particles = ClientProxy.renderHandler.getRenderParticlesHandler();
                if (particles == null) {
                    return;
                }
                PylonLightningBeam beam = new PylonLightningBeam(world, message.x, message.y, message.z,
                        message.endX, message.endY, message.endZ, 1.0F, 1.0F);
                matteroverdrive.client.data.Color color = Reference.COLOR_MATTER.multiplyWithoutAlpha(0.5F);
                beam.setColor(color.getFloatR(), color.getFloatG(), color.getFloatB());
                particles.addEffect(beam, RenderParticlesHandler.Blending.LinesAdditive);
                return;
            }

            EntityFX particle = null;
            if (message.particleType.equalsIgnoreCase("teleport")) {
                particle = new AndroidTeleportParticle(world, message.x, message.y, message.z);
            } else if (message.particleType.equalsIgnoreCase("shockwave")) {
                particle = new ShockwaveParticle(world, message.x, message.y, message.z, message.size);
            }

            if (particle != null && ClientProxy.renderHandler != null) {
                RenderParticlesHandler particles = ClientProxy.renderHandler.getRenderParticlesHandler();
                if (particles != null && message.blending >= 0
                        && message.blending < RenderParticlesHandler.Blending.values().length) {
                    particles.addEffect(particle, RenderParticlesHandler.Blending.values()[message.blending]);
                }
            }
        }
    }
}
