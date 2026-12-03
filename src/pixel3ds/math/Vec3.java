package pixel3ds.math;

/** Vector 3D inmutable con las operaciones básicas. */
public record Vec3(double x, double y, double z) {

    public Vec3 add(Vec3 o) { return new Vec3(x + o.x, y + o.y, z + o.z); }
    public Vec3 sub(Vec3 o) { return new Vec3(x - o.x, y - o.y, z - o.z); }
    public Vec3 mul(double k) { return new Vec3(x * k, y * k, z * k); }
    public double dot(Vec3 o) { return x * o.x + y * o.y + z * o.z; }
    public double length() { return Math.sqrt(dot(this)); }

    public Vec3 normalized() {
        double l = length();
        return l == 0 ? this : mul(1.0 / l);
    }

    public Vec3 rotX(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(x, y * c - z * s, y * s + z * c);
    }

    public Vec3 rotY(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(x * c + z * s, y, -x * s + z * c);
    }

    public Vec3 rotZ(double a) {
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(x * c - y * s, x * s + y * c, z);
    }
}
