package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.entity.player.AndroidPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.lwjgl.input.Keyboard;

import java.util.Map;
import java.util.WeakHashMap;

/** Client-side double-tap forward dash while airborne. */
public class BioticStatAirDash extends AbstractBioticStat {
    private final Map<EntityPlayer, DashState> dashStates = new WeakHashMap<>();

    public BioticStatAirDash(String name, int xp) {
        super(name, xp);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getPlayer().worldObj.isRemote) {
            manageDashing(android);
        }
    }

    @SideOnly(Side.CLIENT)
    private void manageDashing(AndroidPlayer android) {
        EntityPlayerSP player = (EntityPlayerSP) android.getPlayer();
        if (player.onGround) {
            dashStates.remove(player);
            return;
        }

        DashState state = dashStates.get(player);
        if (state == null) {
            state = new DashState();
            dashStates.put(player, state);
        }

        if (!state.hasDashed) {
            int forwardKey = Minecraft.getMinecraft().gameSettings.keyBindForward.getKeyCode();
            boolean forwardDown = forwardKey > 0 && Keyboard.isKeyDown(forwardKey);
            if (forwardDown && !state.wasForwardDown) {
                if (state.clickWindow > 0) {
                    dash(player);
                    state.hasDashed = true;
                    state.clickWindow = 0;
                } else {
                    state.clickWindow = 5;
                }
                state.wasForwardDown = true;
            } else if (!forwardDown) {
                state.wasForwardDown = false;
            }

            if (state.clickWindow > 0) {
                state.clickWindow--;
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void dash(EntityPlayerSP player) {
        Vec3 look = player.getLookVec();
        double x = look.xCoord;
        double y = look.yCoord + 0.75;
        double z = look.zCoord;
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < 1.0E-6) {
            return;
        }

        x /= length;
        y /= length;
        z /= length;
        player.addVelocity(x, y, z);
        for (int i = 0; i < 30; i++) {
            player.worldObj.spawnParticle("cloud",
                    player.posX + player.getRNG().nextGaussian() * 0.5,
                    player.posY + player.getRNG().nextFloat() * player.getEyeHeight(),
                    player.posZ + player.getRNG().nextGaussian() * 0.5,
                    -x, -y, -z);
        }
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
    }

    @Override
    public void changeAndroidStats(AndroidPlayer androidPlayer, int level, boolean enabled) {
    }

    @Override
    public Multimap<String, AttributeModifier> attributes(AndroidPlayer androidPlayer, int level) {
        return null;
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return false;
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        return 0;
    }

    private static class DashState {
        private boolean wasForwardDown;
        private boolean hasDashed;
        private int clickWindow;
    }
}
