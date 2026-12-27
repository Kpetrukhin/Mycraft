public class DroppedItem {
    public int itemId;
    public float x, y, z;
    public float vx, vy, vz;
    public int ageTicks;
    public boolean isFlyingEye;
    public float targetX, targetY, targetZ;
    public int count;
    public boolean isDeathDrop;

    public DroppedItem(int id, float x, float y, float z, float vx, float vy, float vz) {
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
}