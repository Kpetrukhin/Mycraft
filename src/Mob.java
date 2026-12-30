public class Mob {
    public static final int TYPE_CHICKEN = 0;
    public static final int TYPE_PIG = 1;
    public static final int TYPE_ZOMBIE = 2;
    public static final int TYPE_SKELETON = 3;
    public static final int TYPE_BLAZE = 4;
    public static final int TYPE_MAGMA = 5;
    public static final int TYPE_ENDERMAN = 6;
    public static final int TYPE_SPIDER = 7;
    public static final int TYPE_CRYSTAL = 8;
    public static final int TYPE_DRAGON = 9;
    public static final int DRAGON_MAX_HP = 100;

    public static final byte ENTITY_MOB = 0;
    public static final byte ENTITY_DROP = 1;
    public static final byte ENTITY_ARROW = 2;

    // {width*100, height*100, depth*100, hp}
    private static final short[] MOB_SPECS = {
         45,  55,  45,   4, // CHICKEN
         65,  65,  85,  10, // PIG
         60, 165,  45,  20, // ZOMBIE
         45, 165,  32,  20, // SKELETON
         65, 165,  65,  20, // BLAZE
         70,  70,  70,  16, // MAGMA
         70, 240,  70,  40, // ENDERMAN
        200,  60, 240,  16, // SPIDER
        100, 100, 100,   1, // CRYSTAL
        240,  60, 360, DRAGON_MAX_HP // DRAGON
    };

    private static final String MOB_NAMES =
        "chicken=0;курица=0;pig=1;свинья=1;zombie=2;зомби=2;skeleton=3;скелет=3;" +
        "blaze=4;блейз=4;ифрит=4;magma=5;magma_cube=5;магма=5;магмакуб=5;" +
        "enderman=6;эндермен=6;эндермэн=6;spider=7;паук=7;" +
        "crystal=8;end_crystal=8;ender_crystal=8;кристалл=8;" +
        "dragon=9;ender_dragon=9;дракон=9";

    public byte entityType = ENTITY_MOB;
    public int type;
    public int itemId = 0;
    public float x, y, z;
    public float vx = 0f, vy = 0f, vz = 0f;
    public float yaw = 0f;
    public float width, height, depth;
    public float frontWidth;
    public int hp;
    public int hurtTicks = 0;
    public int panicTicks = 0;
    public int waitTicks = 0;
    public int attackCooldown = 0;
    public int jumpCooldown = 0;
    public int flyTicks = 0;
    public int webCooldown = 0;
    public int dragonState = 0;
    public int dragonTimer = 0;
    public float dragonAngle = 0f;
    public float targetX, targetY = 0f, targetZ;
    public boolean onGround = false;
    public boolean isFlying = false;
    public int ageTicks = 0;
    public boolean fromPlayer = false;
    public boolean isFlyingEye = false;
    public int count = 1;
    public boolean isDeathDrop = false;

    public Mob(int type, float x, float y, float z) {
        this.entityType = ENTITY_MOB;
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.targetX = x;
        this.targetZ = z;
        if (type >= 0) {
            int idx = (type <= TYPE_DRAGON) ? type * 4 : TYPE_MAGMA * 4;
            this.width = MOB_SPECS[idx] * 0.01f;
            this.height = MOB_SPECS[idx + 1] * 0.01f;
            this.depth = MOB_SPECS[idx + 2] * 0.01f;
            this.hp = MOB_SPECS[idx + 3];
            this.frontWidth = (type == TYPE_DRAGON) ? 0.80f : this.width;
            if (type == TYPE_SPIDER) this.webCooldown = 160;
            else if (type == TYPE_DRAGON) {
                this.isFlying = true;
                this.dragonTimer = 260;
            }
        }
    }

    public Mob(int id, float x, float y, float z, float vx, float vy, float vz) {
        this.entityType = ENTITY_DROP;
        this.itemId = id;
        this.x = x; this.y = y; this.z = z;
        this.vx = vx; this.vy = vy; this.vz = vz;
    }

    public Mob(float x, float y, float z, float vx, float vy, float vz, boolean fromPlayer) {
        this.entityType = ENTITY_ARROW;
        this.x = x; this.y = y; this.z = z;
        this.vx = vx; this.vy = vy; this.vz = vz;
        this.fromPlayer = fromPlayer;
    }

    public static Mob createDrop(int id, float x, float y, float z, float vx, float vy, float vz) {
        return new Mob(id, x, y, z, vx, vy, vz);
    }

    public static Mob createArrow(float x, float y, float z, float vx, float vy, float vz, boolean fromPlayer) {
        return new Mob(x, y, z, vx, vy, vz, fromPlayer);
    }

    public boolean isHostile() {
        return type >= 0 && type <= TYPE_DRAGON && ((0x2BC >> type) & 1) != 0;
    }

    public static int getMobTypeByName(String name) {
        return (name == null) ? -1 : WorldGen.lookupId(MOB_NAMES, name, -1);
    }
}