package com.ccorp2002.smoothsailing.ship;

import com.ccorp2002.smoothsailing.*;
import com.ccorp2002.smoothsailing.ShipConfig;
import com.ccorp2002.smoothsailing.ShipRegistry;
import com.ccorp2002.smoothsailing.nmsutils.*;
import com.ccorp2002.smoothsailing.ShipListener;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.data.*;
import org.bukkit.util.Vector;
import org.bukkit.entity.*;
import java.util.stream.Collectors;
import java.util.*;

/**
 * Handles collision detection and response for a ship.
 * Detects terrain, entity, and ship-to-ship collisions and calculates appropriate forces.
 */
public class ShipCollision {
    private final ShipInstance ship;

    public ShipCollision(ShipInstance ship) {
        this.ship = ship;
    }
    public Location detect(Location offset) {
        return detect(offset,false);
    }

    /**
     * Detect all collisions and accumulate forces.
     * Only runs if ship is moving or has collision force from previous tick.
     */
    public Location detect(Location offset, boolean checkForLand) {
        final Location original = offset.clone();
        Location newOffset = original.clone();
        Player pilot = null;
        if (ship.driver instanceof Player) {
            pilot = (Player)ship.driver;
        }
        //Vector3f totalForce = new Vector3f(0, 0, 0);
        int xzCollisionCount = 0;
        int collisionCount = 0;
        int groundContact = 0;
        int xCollision = 0;
        int zCollision = 0;
        boolean canEnterAt = true;
        if (!checkForLand) {
            int MIN_BY = (int)ship.model.minY;
            if (MIN_BY <= ship.getWorld().getMinHeight()+1) {
                newOffset.setY(0);
                return newOffset;
            } else {
                int MAX_BY = (int)ship.model.maxY;
                if (MAX_BY >= ship.getWorld().getMaxHeight()-1) {
                    newOffset.setY(0);
                    return newOffset;
                }
            }
            return newOffset;
        } else if (checkForLand || ship.isLandcraft) {
            int obx = offset.getBlockX();
            int obz = offset.getBlockZ();

            int MIN_BY = (int)ship.model.minY;
            if (MIN_BY <= ship.getWorld().getMinHeight()) {
                newOffset.setX(0);
                newOffset.setY(0);
                newOffset.setZ(0);
                return newOffset;
            }
            List<MobileBlockState> FILTERED_LIST = ship.BLOCK_STATES.stream().parallel()
                .filter(p -> p.by() <= MIN_BY && p.getBlockData().getMaterial().isSolid())
                .collect(Collectors.toList());
            
            for (MobileBlockState bs : FILTERED_LIST) {
                Location newLoc = bs.getLocation().clone().add(offset.toVector());
                if (!newLoc.isChunkLoaded()) {
                    canEnterAt = false;
                    newOffset.setX(0);
                    newOffset.setY(0);
                    newOffset.setZ(0);
                    return newOffset;
                }
                Block block = NmsUtils.getBukkitBlockFast(newLoc);
                if (pilot != null) {
                    for (final com.ccorp2002.smoothsailing.utils.claims.IClaimInterface ICLAIM : SmoothSailingPlugin.INSTANCE.CLAIM_INTEFACES) {
                        if (!canEnterAt) break;
                        if (!ICLAIM.canEnterAt(pilot,newLoc)) canEnterAt = false;
                        if (!NmsUtils.withinWorldBorder(newLoc)) canEnterAt = false;
                        
                    }
                }
                if (!canEnterAt) {
                    newOffset.setX(0);
                    newOffset.setY(0);
                    newOffset.setZ(0);
                    return newOffset; 
                }
                if (MobileBlockState.doesShipHave(ship,newLoc)) {
                    continue;
                }
                if ((block.isSolid() && (!ShipPhysics.isDataMedium(block))) && !(ShipPhysics.LANDCRAFT_PASSTHROUGH.contains(block.getType()) && ship.isLandcraft)) {
                    if (ship.isLandcraft && offset.getBlockY() != 0 && (block.isSolid()) && (block.getX() == bs.bx() || block.getZ() == bs.bz()) && bs.getBlockData().getMaterial() == Material.GRINDSTONE) {
                        Block checked = bs.getLocation().getBlock().getRelative(0,offset.getBlockY(),0);
                        boolean foundGround = false;
                        for (int checkDist = 0; checkDist <= (Math.abs(offset.getBlockY())); checkDist++) {
                            if (!MobileBlockState.doesShipHave(ship,checked.getLocation()) && checked.isSolid() && !foundGround) {
                                foundGround = true;
                            } else if (!foundGround) checked = checked.getRelative(0,offset.getBlockY(),0);
                        }
                        if (foundGround) groundContact++;
                    }
                    if (ship.isLandcraft && offset.getBlockX() != 0 && (block.isSolid())) {
                        Block checked = bs.getLocation().getBlock().getRelative(offset.getBlockX(),0,0);
                        boolean foundGround = false;
                        for (int checkDist = 0; checkDist <= (Math.abs(offset.getBlockX())); checkDist++) {
                            if (!MobileBlockState.doesShipHave(ship,checked.getLocation()) && checked.isSolid() && !foundGround) {
                                foundGround = true;
                            } else if (!foundGround) checked = checked.getRelative(offset.getBlockX(),0,0);
                        }
                        if (foundGround) {
                            xCollision += offset.getBlockX();
                            xzCollisionCount++;
                        }
                    }
                    if (ship.isLandcraft && offset.getBlockZ() != 0 && (block.isSolid())) {
                        Block checked = bs.getLocation().getBlock().getRelative(0,0,offset.getBlockZ());
                        boolean foundGround = false;
                        for (int checkDist = 0; checkDist <= (Math.abs(offset.getBlockZ())); checkDist++) {
                            if (!MobileBlockState.doesShipHave(ship,checked.getLocation()) && checked.isSolid() && !foundGround) {
                                foundGround = true;
                            } else if (!foundGround) checked = checked.getRelative(0,0,offset.getBlockZ());
                        }
                        if (foundGround) {
                            zCollision += offset.getBlockZ();
                            xzCollisionCount++;
                        }
                    }
                }
            }
        }
        if (collisionCount > 0 || xzCollisionCount > 0) {
            if (ship.isLandcraft) {
                newOffset.setY(0d);
                if (groundContact >= 2) newOffset.setY(0);
                else newOffset.setY(-1);
                if (newOffset.getBlockX() != 0 || newOffset.getBlockZ() != 0) {
                    if (newOffset.getBlockX() != 0) newOffset.setX((double)ShipPhysics.CLAMP_VALUE((float)newOffset.getX(),-1,1));
                    if (newOffset.getBlockZ() != 0) newOffset.setZ((double)ShipPhysics.CLAMP_VALUE((float)newOffset.getZ(),-1,1));
                    newOffset.setY(1);
                    if (groundContact >= 2 && !(collisionCount > 0)) newOffset.setY(0);
                    else if (groundContact < 2 || collisionCount == 0) newOffset.setY(-1);
                    else if (collisionCount > 0 && offset.getBlockY() <= 0) {
                        newOffset.setX(0);
                        newOffset.setY(1);
                        newOffset.setZ(0);
                    }
                }
                if (groundContact >= 2) newOffset.setY(0d);
                else if (groundContact < 1) {
                    newOffset.setY(-1d);
                }
                if (xzCollisionCount >= 2) newOffset.setY(1d);
                newOffset.setX((double)ShipPhysics.CLAMP_VALUE((float)original.getX(),-1,1));
                newOffset.setZ((double)ShipPhysics.CLAMP_VALUE((float)original.getZ(),-1,1));
                ship.physics.currentSpeed = 0f; 
                ship.physics.currentYVelocity = 0f;
            } else {
                ship.physics.currentSpeed = 0f; 
                ship.physics.currentYVelocity = 0f;
            }
            if (SmoothSailingPlugin.DEBUG_DUMP || SmoothSailingPlugin.DEBUG) {
                System.out.println("NUM GROUND CONTACT: "+groundContact);
                System.out.println("NUM Y-COLLISION COUNT: "+collisionCount);
                System.out.println("NUM XZ-COLLISION COUNT: "+xzCollisionCount);
            }
            //System.out.println("x: "+newOffset.getBlockX()+" y: "+newOffset.getBlockY()+" z: "+newOffset.getBlockZ());
            //System.out.println("Collision: "+collisionCount);
            return newOffset;
        } else {
            return newOffset;
        }
    }

    public static boolean isOnGround(ShipInstance ship) {
        return isOnGround(ship,0,-1,0);
    }

    public static boolean isOnGround(ShipInstance ship, Vector vec) {
        return isOnGround(ship,vec.getBlockX(),vec.getBlockY(),vec.getBlockZ());
    }

    public static boolean isOnGround(ShipInstance ship, int dx, int dy, int dz) {
        Set<Vector> bottomLocs = new it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet<>(ship.BLOCK_STATES.size(),0.75f,MobileBlockState.HASH_STRAT);
        Set<Vector> translatedBottomLocs = new it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet<>(ship.BLOCK_STATES.size(),0.75f,MobileBlockState.HASH_STRAT);
        World world = ship.getWorld();
        if (ship.minY() <= (int) world.getMinHeight()+1) {
            return true;
        }
        MobileBlockState.MobileStateSet hitBox = ship.BLOCK_STATES;
        Vector corner1 = new Vector(ship.minX(), ship.minY()-2, ship.minZ());
        Vector corner2 = new Vector(ship.maxX(), ship.minY()+1, ship.maxZ());
        Set<Vector> SOLID_BOX = getSolidBounds(ship, corner1, corner2);
        for (Vector location : SOLID_BOX) {
            int test = getMinYAt(ship, location);
            if (test == -1) {
                continue;
            }
            bottomLocs.add(new Vector(location.getBlockX(), test, location.getBlockZ()));
        }
        Vector offset = new Vector(dx, dy, dz);
        Vector down = new Vector(0, -1, 0);
        boolean bottomLocsOnGround = false;
        for (Vector bottomLoc : bottomLocs) {
            translatedBottomLocs.add(bottomLoc.clone().add(offset));
            Vector lowered = bottomLoc.clone().add(down);
            BlockData testType = NmsUtils.toBukkitBlockDataFast(world,lowered);
            //If the lowest part of the bottom locs touch the ground, return true anyways
            if (ShipPhysics.isDataMedium(testType)) continue;

            bottomLocsOnGround = true;
        }
        boolean translatedBottomLocsInAir = true;
        for (Vector translatedBottomLoc : translatedBottomLocs) {
            Vector beneath = translatedBottomLoc.clone().add(down);
            BlockData testType = NmsUtils.toBukkitBlockDataFast(world,beneath);
            if (hitBox.contains(beneath) ||
                    bottomLocs.contains(beneath) ||
                    ShipPhysics.isDataMedium(testType)) {
                continue;
            }
            translatedBottomLocsInAir = false;
            break;
        }
        if (dy > 0) {
            return bottomLocsOnGround && translatedBottomLocsInAir;
        }
        return !translatedBottomLocsInAir;
    }
    
    public static int getMinYAt(ShipInstance ship, Vector TEST) {
        Vector checked = TEST.clone();
        int HARD_MIN = ship.getWorld().getMinHeight()+1;
        while (ship.BLOCK_STATES.contains(checked) && checked.getBlockY() >= HARD_MIN) {
            checked = checked.setY(checked.getBlockY()-1);
            if (!ship.BLOCK_STATES.contains(checked)) {
                checked = checked.setY(checked.getBlockY()+1);
                break;
            }
        }
        return checked.getBlockY();
    }

    public static Set<Vector> getSolidBounds(ShipInstance ship) {
        Set<Vector> SOLIDBOX = new it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet<>(ship.BLOCK_STATES.size(),0.75f,MobileBlockState.HASH_STRAT);
        
        int minX = ship.minX();
        int minY = ship.minY();
        int minZ = ship.minZ();

        int maxX = ship.maxX();
        int maxY = ship.maxY();
        int maxZ = ship.maxZ();
        Iterator<Vector> VECTORS = new Iterator<Vector>() {
            private int lastX = minX;
            private int lastY = minY;
            private int lastZ = minZ;
            @Override
            public boolean hasNext() {
                return lastZ <= maxZ;
            }

            @Override
            public Vector next() {
                Vector output = new Vector(lastX,lastY,lastZ);
                lastX++;
                if (lastX > maxX){
                    lastX = minX;
                    lastY++;
                }
                if(lastY > maxY){
                    lastY = minY;
                    lastZ++;
                }
                return output;
            } 
        };
        for (Vector vec : getIterableFromIterator(VECTORS)) {
            SOLIDBOX.add(vec);
        }
        return SOLIDBOX;
    }
    public static Set<Vector> getSolidBounds(ShipInstance ship, Vector corner1, Vector corner2) {
        Set<Vector> SOLIDBOX = new it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet<>(ship.BLOCK_STATES.size(),0.75f,MobileBlockState.HASH_STRAT);
        
        int minX = corner1.getBlockX();
        int minY = corner1.getBlockY();
        int minZ = corner1.getBlockZ();

        int maxX = corner2.getBlockX();
        int maxY = corner2.getBlockY();
        int maxZ = corner2.getBlockZ();
        Iterator<Vector> VECTORS = new Iterator<Vector>() {
            private int lastX = minX;
            private int lastY = minY;
            private int lastZ = minZ;
            @Override
            public boolean hasNext() {
                return lastZ <= maxZ;
            }

            @Override
            public Vector next() {
                Vector output = new Vector(lastX,lastY,lastZ);
                lastX++;
                if (lastX > maxX){
                    lastX = minX;
                    lastY++;
                }
                if(lastY > maxY){
                    lastY = minY;
                    lastZ++;
                }
                return output;
            } 
        };
        for (Vector vec : getIterableFromIterator(VECTORS)) {
            SOLIDBOX.add(vec);
        }
        return SOLIDBOX;
    }

    public static <T> Iterable<T> getIterableFromIterator(Iterator<T> iterator) {
        return new Iterable<T>() {
            @Override
            public Iterator<T> iterator()
            {
                return iterator;
            }
        };
    }
}
