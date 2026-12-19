package cn.cellfloat.monitor;

/** A failed optional location request must not stop an otherwise permitted service. */
final class ForegroundMode {
    /** Attempt the optional upgrade only on a provider transition or fresh foreground start. */
    static final class Source {
        private String previous;
        boolean changed(String provider){
            if(java.util.Objects.equals(previous,provider))return false;
            previous=provider;return true;
        }
        boolean matches(String provider){return provider!=null&&provider.equals(previous);}
    }
    interface Starter { void start(int types); }
    static boolean start(int base,int location,boolean wantsLocation,Starter starter){
        if(wantsLocation){
            try{
                starter.start(base|location);
                return true;
            }catch(SecurityException denied){
                // Permission/provider changes can race the foreground service request.
                // Retry only the original non-location service. A second failure propagates.
            }
        }
        starter.start(base);
        return false;
    }
}
