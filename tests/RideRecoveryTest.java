package cn.cellfloat.monitor;
public class RideRecoveryTest {
    public static void main(String[] args){
        RideMeter ride=new RideMeter();ride.ms=10000;ride.km=0.12;
        String valid=ride.encode();
        if(!RideMeter.parse(valid).encode().equals(valid))throw new AssertionError();
        for(String bad:new String[]{valid.replace("0.12","Infinity"),valid.replace("0.12","NaN"),
            valid.replace("0.12","-1"),"1,2,3"}){
            try{RideMeter.parse(bad);throw new AssertionError("accepted damaged ride");}
            catch(IllegalArgumentException expected){}
        }
        System.out.println("Ride recovery guards passed");
    }
}
