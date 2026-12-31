package cn.cellfloat.monitor;

/** Positions are expressed as fractions of the available display. */
final class DashLayout {
    static final int DATE=11,WEATHER=12,TEMP=13,HUM=14,PET=15;
    static final int LIVE=0, FULL=1, GPS_ONLY=2, BMS_ONLY=3, OFFLINE=4;
    static final int DEFAULT_SET=4;
    static final int DATA_FIELDS=(1<<DATE)-1;
    static int safePreset(int style){return style>=0&&style<presets.length?style:DEFAULT_SET;}
    static boolean keepSlots(boolean editor,int preview,boolean locked,boolean enabled){
        return enabled&&!locked&&(!editor||preview==LIVE);
    }
    // Exactly the same validity and placeholder rules as FloatBar. The clock
    // and local weather are dashboard-only and never gain placeholders.
    static int visible(int selected,String[] fields,int extras,boolean keep,boolean locked,boolean clockPreference){
        int metrics=DisplayPolicy.visible(selected,DisplayPolicy.available(fields),keep,locked);
        return displayMask(selected,metrics|(extras&~DATA_FIELDS),clockPreference);
    }
    // Only the editor may substitute sample readings. Time and weather always use live values.
    static String[] readings(boolean editor,int preview,String[] live,String[] samples){
        if(!editor||preview==LIVE)return live;
        int allowed=preview==FULL?DATA_FIELDS:preview==GPS_ONLY?7<<8:preview==BMS_ONLY?63:0;
        String[] values=new String[11];
        for(int i=0;i<11;i++)if((allowed&(1<<i))!=0)values[i]=samples[i];
        return values;
    }
    static int displayMask(int selected,int available,boolean clockPreference){
        int mask=selected&available&0x7fff;
        if(mask==0&&(selected&0x7fff)!=0&&!clockPreference)return 1<<DATE;
        return mask;
    }
    static String positionKey(String prefix,int id,int theme,int mask){
        // Retain existing v6 layout keys and the companion's mask-independent position.
        return prefix+"v6."+theme+"."+(id==PET?"":mask+".");
    }
    static String sizeKey(String prefix,int id,int theme,int mask,int chosen){
        // A smaller set gets a fresh auto-fit. Manual sizing in that temporary
        // layout must not change the full set when data returns.
        if(id<DATE&&(mask&DATA_FIELDS)!=(chosen&DATA_FIELDS))
            return positionKey(prefix,id,theme,mask)+"size";
        return prefix+"size";
    }
    static final int[][] presets={
        {8,2,6,9,10,11,12,13,14},
        {2,0,1,3,4,5,6,9,8},
        {8,9,10,11,12,13,14},
        {8,2,6,9,10},
        {0,1,2,3,4,5,6,7,8,9,10,11,12,13,14},
        {11,12,13,14,8,9,10,2,6}
    };
    static int slot(int style,int id){
        int[] ids=presets[style];
        for(int i=0;i<ids.length;i++)if(ids[i]==id)return i;
        return -1;
    }
    static float[] box(int style,int id,boolean wide){
        if(id==PET)return wide?new float[]{.89f,.84f,.16f,.25f}:new float[]{.82f,.91f,.25f,.14f};
        int pos=slot(style,id);
        if(pos<0)return new float[]{.5f,.5f,.27f,.15f};
        int n=presets[style].length;
        boolean hero=style!=4&&style!=5;
        if(hero&&pos==0)return wide?new float[]{.21f,.41f,.39f,.74f}:new float[]{.5f,.20f,.96f,.37f};
        int cols=style==4?(wide?5:3):style==5?3:2;
        int j=hero?pos-1:pos;
        int rows=(n-(hero?1:0)+cols-1)/cols;
        float x0=hero&&wide?.42f:0,y0=hero&&!wide?.4f:0;
        float w=(1-x0)/cols,h=((wide?.69f:.82f)-y0)/rows;
        return new float[]{x0+(j%cols+.5f)*w,y0+(j/cols+.5f)*h,w*.95f,h*.91f};
    }
}
