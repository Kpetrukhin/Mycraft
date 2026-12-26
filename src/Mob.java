public class Mob {
    public static final int TYPE_CHICKEN = 0;
    public static final int TYPE_PIG = 1;
    public static final int TYPE_ZOMBIE = 2;
    public static final int TYPE_SKELETON = 3;
    public static final int TYPE_BLAZE = 4;
    public static final int TYPE_MAGMA = 5;
    

    public int type;
    public float x, y, z;
    public float vy = 0f;
    public float yaw = 0f;
    public float width, height, depth;
    public int hp;
    public int hurtTicks = 0;
    public int panicTicks = 0;
    public int waitTicks = 0;
    public int attackCooldown = 0;
    public int jumpCooldown = 0;
    public float targetX, targetZ;
    public boolean onGround = false;

    public Mob(int type, float x, float y, float z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.targetX = x;
        this.targetZ = z;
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
        } else {
            this.width = 0.70f; this.height = 0.70f; this.depth = 0.70f; this.hp = 16;
        }
        
        
    }

    public boolean isHostile() {
        return type == TYPE_ZOMBIE || type == TYPE_SKELETON;
    }
}