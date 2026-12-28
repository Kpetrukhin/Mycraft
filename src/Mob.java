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
    public int dragonState = 0; // 0=полёт, 1=подлёт к центру, 2=сидит на центре, 3=взлёт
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
            if (type == TYPE_CHICKEN) {
                this.width = 0.45f; this.height = 0.55f; this.depth = 0.45f; this.hp = 4;
            } else if (type == TYPE_PIG) {
                this.width = 0.65f; this.height = 0.65f; this.depth = 0.85f; this.hp = 10;
            } else if (type == TYPE_ZOMBIE) {
                this.width = 0.60f; this.height = 1.65f; this.depth = 0.45f; this.hp = 20;
            } else if (type == TYPE_SKELETON) {
                // Скелет: 16 в высоту, 6 в ширину, 4 в длину
                this.width = 0.45f; this.height = 1.65f; this.depth = 0.32f; this.hp = 20;
            } else if (type == TYPE_BLAZE) {
                this.width = 0.65f; this.height = 1.65f; this.depth = 0.65f; this.hp = 20;
            } else if (type == TYPE_MAGMA) {
                this.width = 0.70f; this.height = 0.70f; this.depth = 0.70f; this.hp = 16;
            } else if (type == TYPE_ENDERMAN) {
                // Эндермен: 24 в высоту, 7 в ширину и длину
                this.width = 0.70f; this.height = 2.40f; this.depth = 0.70f; this.hp = 40;
            } else if (type == TYPE_SPIDER) {
                // Паук: 6 в высоту, 20 в ширину, 24 в длину
                this.width = 2.00f; this.height = 0.60f; this.depth = 2.40f; this.hp = 16;
                this.webCooldown = 160;
            } else if (type == TYPE_CRYSTAL) {
                // Эндер кристалл: куб 16x16 пикселей (1x1x1 блок), 1 HP
                this.width = 1.00f; this.height = 1.00f; this.depth = 1.00f; this.hp = 1;
            } else if (type == TYPE_DRAGON) {
                // Эндер дракон: трапеция, перед 6h x 8w, зад 6h x 24w, длина 36, 100 HP
                this.frontWidth = 0.80f;
                this.width = 2.40f; this.height = 0.60f; this.depth = 3.60f; this.hp = DRAGON_MAX_HP;
                this.isFlying = true;
                this.dragonState = 0;
                this.dragonTimer = 260;
            } else {
                this.width = 0.70f; this.height = 0.70f; this.depth = 0.70f; this.hp = 16;
            }
            if (type != TYPE_DRAGON) this.frontWidth = this.width;
        }
    }

    public Mob(int id, float x, float y, float z, float vx, float vy, float vz) {
        this.entityType = ENTITY_DROP;
        this.itemId = id;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.ageTicks = 0;
        this.isFlyingEye = false;
        this.count = 1;
        this.isDeathDrop = false;
    }

    public Mob(float x, float y, float z, float vx, float vy, float vz, boolean fromPlayer) {
        this.entityType = ENTITY_ARROW;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.ageTicks = 0;
        this.fromPlayer = fromPlayer;
    }

    public static Mob createDrop(int id, float x, float y, float z, float vx, float vy, float vz) {
        Mob d = new Mob(-1, x, y, z);
        d.entityType = ENTITY_DROP;
        d.itemId = id;
        d.vx = vx;
        d.vy = vy;
        d.vz = vz;
        d.ageTicks = 0;
        d.isFlyingEye = false;
        d.count = 1;
        d.isDeathDrop = false;
        return d;
    }

    public static Mob createArrow(float x, float y, float z, float vx, float vy, float vz, boolean fromPlayer) {
        Mob a = new Mob(-1, x, y, z);
        a.entityType = ENTITY_ARROW;
        a.vx = vx;
        a.vy = vy;
        a.vz = vz;
        a.ageTicks = 0;
        a.fromPlayer = fromPlayer;
        return a;
    }

    public boolean isHostile() {
        return type == TYPE_ZOMBIE || type == TYPE_SKELETON || type == TYPE_BLAZE ||
               type == TYPE_MAGMA || type == TYPE_SPIDER || type == TYPE_DRAGON;
    }

    public static int getMobTypeByName(String name) {
        if (name == null) return -1;
        if (name.equals("chicken") || name.equals("курица")) return TYPE_CHICKEN;
        if (name.equals("pig") || name.equals("свинья")) return TYPE_PIG;
        if (name.equals("zombie") || name.equals("зомби")) return TYPE_ZOMBIE;
        if (name.equals("skeleton") || name.equals("скелет")) return TYPE_SKELETON;
        if (name.equals("blaze") || name.equals("блейз") || name.equals("ифрит")) return TYPE_BLAZE;
        if (name.equals("magma") || name.equals("magma_cube") || name.equals("магма") || name.equals("магмакуб")) return TYPE_MAGMA;
        if (name.equals("enderman") || name.equals("эндермен") || name.equals("эндермэн")) return TYPE_ENDERMAN;
        if (name.equals("spider") || name.equals("паук")) return TYPE_SPIDER;
        if (name.equals("crystal") || name.equals("end_crystal") || name.equals("ender_crystal") || name.equals("кристалл")) return TYPE_CRYSTAL;
        if (name.equals("dragon") || name.equals("ender_dragon") || name.equals("дракон")) return TYPE_DRAGON;
        return -1;
    }
}