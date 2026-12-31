package cn.cellfloat.monitor;
final class RideLightTest {
    public static void main(String[] args){
        RideLight l=new RideLight();String[] f=new String[11];f[8]="60";f[2]="22";f[5]="-1500";
        l.update(2,120,3000,20,0,1,42,f);check(l.color==RideLight.IN&&l.level==.5f);
        l.update(2,120,3000,20,0,-1,42,f);check(l.color==RideLight.OUT);
        l.update(2,120,3000,20,0,0,42,f);check(l.color==42);
        l.update(1,120,3000,20,55,1,42,f);check(l.fast&&l.color==RideLight.FAST&&f[8].equals("60"));
        f[2]="0";l.update(1,120,3000,20,55,1,42,f);check(l.low&&l.fast&&l.color==RideLight.LOW);
        f[2]="—";f[8]="Infinity";l.update(1,120,3000,20,55,1,42,f);check(!l.fast&&!l.low&&l.level==0);
        System.out.println("Ride lighting, sign, missing data and warning priority passed");
    }
    static void check(boolean test){if(!test)throw new AssertionError();}
}
