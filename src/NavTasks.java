package cn.cellfloat.monitor;

import java.lang.reflect.Method;
import java.util.List;

/** Only considers live, single-user Amap tasks. No task contents are stored. */
final class NavTasks {
    static boolean match(int user,int expected,int display,int source,int tid,int wanted,
                         String base,String top,int count){
        return user==expected&&source>=0&&display==source&&tid>0&&(wanted==-1||wanted==tid)
            &&count>0&&NavLaunch.PKG.equals(base)&&NavLaunch.PKG.equals(top);
    }
    static List<?> read(Object service,Class<?> api)throws Exception{
        for(Method m:api.getMethods()){
            if(!m.getName().equals("getTasks"))continue;
            Object value;
            switch(m.getParameterCount()){
                case 1:value=m.invoke(service,100);break;
                case 2:value=m.invoke(service,100,false);break;
                case 3:value=m.invoke(service,100,false,true);break;
                case 4:value=m.invoke(service,100,false,true,-1);break;
                default:continue;
            }
            if(value instanceof List)return (List<?>)value;
        }
        throw new IllegalStateException("无法查询任务");
    }
}
