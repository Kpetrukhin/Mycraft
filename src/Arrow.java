public class Arrow {
    public float x, y, z;
    public float vx, vy, vz;
    public int ageTicks = 0;
    public boolean fromPlayer;

    public Arrow(float x, float y, float z, float vx, float vy, float vz, boolean fromPlayer) {
        this.x = x; this.y = y; this.z = z;
        this.vx = vx; this.vy = vy; this.vz = vz;
        this.fromPlayer = fromPlayer;
    }
}