package cn.cellfloat.monitor;

import static java.lang.Math.*;

/** Original miniature ink drawings in a 100-unit square. A first pass unifies the paper rim. */
abstract class InkPal {
    static final int K=0x282039,W=0xfffae8,P=0xff8496,Y=0xffca38,O=0xff8146,B=0x75d8ff,
        G=0x96de81,V=0xba9bff,R=0xf45147,M=0x58dfbe,N=-1;
    boolean rim;
    abstract void path(String data,int fill,int line,float width);
    abstract void oval(float x,float y,float a,float b,int fill,int line,float width);
    abstract void push(float x,float y,float angle);
    abstract void pop();
    void p(String data,int c){path(data,rim?W:c,rim?W:K,rim?7:3.2f);}
    void l(String data){path(data,N,rim?W:K,rim?6:2.6f);}
    void e(float x,float y,float a,float b,int c){oval(x,y,a,b,rim?W:c,rim?W:K,rim?7:3);}
    void dot(float x,float y,float a,float b,int c){if(!rim)oval(x,y,a,b,c,N,0);}
    void eyes(float x,float y,float gap,float blink){
        for(int i=-1;i<=1;i+=2){
            dot(x+i*gap,y,2.2f,blink>.92?1:3.4f,K);
            dot(x+i*(gap+4),y+5,3.6f,1.9f,P);
        }
    }
    void star(float x,float y,float tilt){
        push(x,y,tilt);p("M0 -9 Q1 -2 7 0 Q1 2 0 9 Q-1 2 -7 0 Q-1 -2 0 -9Z",Y);pop();
    }
    void draw(int id,long ms){
        double t=(ms%4800)*PI/2400;
        for(int j=0;j<2;j++){
            rim=j==0;
            if(id<35)still(id);else if(id<=44)live(id,t);else puffer(id-45,t);
        }
    }
    private void still(int id){
        switch(id){
        case 25: // self-appointed royalty
            p("M27 87 C9 67 32 55 42 62 C49 56 28 29 52 24 C80 17 84 51 62 53 Q60 66 74 71 Q81 86 60 87Z",W);
            p("M59 41 Q68 36 78 42 Q98 44 81 50 Q57 54 59 41Z",O);
            p("M41 28 L31 14 L43 18 L47 8 L53 18 L62 12 L59 25Z",Y);
            l("M23 71 Q42 62 45 73 Q39 84 28 80 M48 34 L55 32");
            dot(54,38,2.2f,2,K);dot(48,44,5,3,P);star(15,43,17);break;
        case 26:
            push(50,52,-10);
            p("M-32 -6 C-54 -38 -1 -50 24 -34 Q47 -26 31 -3 L30 32 Q15 39 -30 31Z",O);
            p("M-25 -9 C-39 -30 3 -39 22 -27 Q33 -20 23 -7 L23 25 L-23 24Z",W);
            p("M-9 -23 L6 -26 L10 -15 L-5 -12Z",Y);
            eyes(-1,1,12,0);l("M-6 12 Q0 6 5 11 M-14 31 L-18 38 M11 33 L16 38");pop();break;
        case 27:
            p("M24 64 Q9 64 10 50 Q24 49 28 56 Q25 39 39 42 Q47 58 30 69Z",R);
            p("M25 63 C48 81 71 62 56 49 C36 42 36 18 59 21 C99 26 95 89 51 87 Q27 85 25 63Z",O);
            l("M52 21 Q29 1 17 26 M60 19 Q48 7 41 12 M61 53 L74 45 M61 63 L78 66 M50 70 L54 81 M41 24 L29 31");
            e(44,30,7,8,W);e(60,29,7,9,W);dot(42,31,3,3,K);dot(58,31,3,3,K);dot(68,39,5,3,P);break;
        case 28:
            p("M31 67 L29 52 Q7 56 11 32 Q15 24 23 32 L23 39 L30 38 C26 2 64 7 63 29 L63 46 Q72 50 72 35 C79 21 98 47 81 57 L64 61 L63 70Z",G);
            p("M21 65 L76 63 L69 87 L30 88Z",P);l("M23 72 L73 71 M34 24 L26 19 M60 21 L68 15 M39 51 L36 56 M54 51 L57 56");
            eyes(46,33,10,0);l("M44 41 L50 41");star(50,14,17);break;
        case 29:
            p("M70 65 C100 59 78 26 69 38 Q68 43 79 46 Q86 57 65 55Z",O);
            p("M12 69 Q8 51 21 43 L20 24 L35 36 Q47 30 56 35 L71 24 L70 46 Q83 55 79 68 Q48 81 12 69Z",Y);
            l("M23 49 L36 50 M50 50 L62 48 M40 56 Q44 61 48 56 M43 59 L43 62 M13 53 L8 50 M15 60 L8 61");
            dot(31,51,2,3,K);dot(56,51,2,3,K);e(27,71,10,5,W);e(60,71,10,5,W);break;
        case 30:
            p("M10 63 Q4 43 24 41 C24 5 70 6 69 29 Q94 24 85 48 C105 68 70 82 60 75 Q42 96 29 74 Q11 80 10 63Z",W);
            e(48,49,23,22,Y);eyes(47,47,10,0);l("M42 59 Q47 52 53 59 M32 41 L40 38 M54 37 L61 40");
            p("M58 50 Q68 63 58 64 Q51 63 58 50Z",B);break;
        case 31:
            p("M12 60 Q15 46 20 45 C6 9 45 11 48 31 Q52 29 56 30 C66 6 94 19 82 46 C104 82 8 95 12 60Z",G);
            e(31,34,11,12,W);e(69,32,11,12,W);
            dot(36,35,4,5,K);dot(64,34,4,5,K);
            l("M22 53 Q51 61 77 50");p("M48 57 Q47 79 58 75 Q65 72 60 56Z",P);dot(22,47,5,3,P);dot(78,44,5,3,P);break;
        case 32:
            p("M33 40 Q38 53 26 70 Q18 89 52 86 Q87 89 70 66 Q62 54 66 40Z",W);
            p("M11 45 C14 19 37 6 61 14 Q87 20 90 47 C81 56 19 55 11 45Z",R);
            dot(32,33,8,7,W);dot(54,23,6,5,W);dot(72,38,7,7,W);
            eyes(48,62,11,0);l("M43 73 Q48 78 55 71");break;
        case 33:
            p("M66 48 Q90 23 90 37 L85 49 Q99 80 69 60Z",B);
            p("M19 47 Q22 29 40 32 L50 17 Q62 16 58 34 Q80 42 72 61 Q66 79 38 74 Q11 71 19 47Z",B);
            e(29,44,12,13,W);dot(25,44,4,5,K);p("M20 55 Q5 48 9 60 Q12 67 23 60Z",P);
            p("M44 52 Q63 41 59 57 Q55 67 44 52Z",M);l("M63 43 L66 47 M61 63 L64 59");e(16,21,4,4,W);break;
        case 34:
            for(int i=0;i<8;i++){push(49,48,45*i+7);e(0,-25,11,15,W);pop();}
            e(49,48,24,24,Y);p("M26 40 L72 39 Q67 61 52 46 L48 43 Q34 63 26 40Z",K);
            l("M41 57 Q52 65 59 54");dot(34,44,3,1,W);dot(58,43,3,1,W);break;
        }
    }
    private void live(int id,double t){
        float a=(float)sin(t*3),b=(float)cos(t*3),blink=(float)cos(2*t+.2);
        switch(id){
        case 35:
            float jump=abs(a);
            push(50,58-12*jump,5*b);
            for(int s=-1;s<=1;s+=2){
                push(12*s,-13,s*(16+13*b));e(0,-9,7,16,W);dot(0,-10,3,10,P);pop();
                e(12*s,21+3*jump,9,6,P);
            }
            e(0,3,26,22,W);eyes(0,0,11,blink);l("M-4 7 Q0 14 5 7");pop();
            l("M21 83 L31 83 M68 83 L77 83");break;
        case 36:
            p("M19 81 Q17 58 26 48 L22 16 L39 27 Q48 22 56 26 L72 16 L71 45 Q84 69 68 82Z",W);
            p("M24 20 L35 28 L25 34Z",O);
            l("M31 57 Q49 64 65 56 M38 45 Q42 51 46 45 Q50 51 55 45");
            eyes(46,37,11,blink);e(47,64,6,6,Y);
            push(67,66,14+23*a);p("M-6 3 Q-13 -10 -8 -23 Q1 -36 10 -24 L8 0",W);dot(0,-19,5,5,P);pop();break;
        case 37:
            for(int i=0;i<3;i++){
                float f=(float)((t*2/PI+i*.32)%1);
                push(28+i*21,52+31*f,10);if(f<.88)p("M0 -5 Q-9 6 0 6 Q8 6 0 -5Z",B);pop();
            }
            push(48+5*a,41,3*b);
            p("M-32 7 Q-40 -6 -23 -11 Q-11 -36 10 -20 Q26 -20 27 -6 Q46 -1 33 14 Q4 22 -26 16Z",W);
            eyes(0,0,11,blink);dot(0,8,3,3,K);pop();break;
        case 38:
            push(54,58+2*b,5*a);
            e(-21,18,5,5,B);e(21,18,5,5,B);
            p("M-39 7 Q-34 15 -22 14 L30 14 L39 6 Q32 9 -39 7Z",P);
            push(-25,-10,30*a);p("M0 0 Q-24 -9 -13 -21 Q-11 -9 4 -7Z",O);pop();
            p("M-32 5 L-32 -10 Q-30 -18 -17 -15 L2 -15 C-2 -46 31 -41 29 -25 Q42 -25 39 -16 Q34 -8 25 -8 L23 6 L10 6 L9 0 L-19 0 L-20 6Z",O);
            push(10,-30,14*a);e(-5,7,6,12,K);pop();dot(22,-27,2,3,K);dot(37,-23,4,3,K);pop();break;
        case 39:
            push(50,50,30*a);
            p("M0 -40 L11 -15 L39 -12 L18 7 L24 35 L0 21 L-25 35 L-19 8 L-39 -12 L-11 -15Z",Y);
            eyes(0,-2,10,blink);p("M-6 4 Q0 19 7 4Z",P);pop();
            star(18,21,45*b);star(83,74,45*a);break;
        case 40:
            push(50,45+6*b,4*a);
            for(int i=-2;i<=2;i++){
                push(i*10,6,(float)sin(3*t+i)*20);
                p("M-4 0 Q-8 18 -1 26 Q5 31 4 20 Q0 11 5 0Z",i%2==0?V:P);pop();
            }
            e(0,-3,31+3*a,23-2*a,V);eyes(0,0,12,blink);
            dot(-12,-15,6,3,W);dot(-2,-17,2,2,W);l("M-4 7 Q0 11 4 7");pop();break;
        case 41:
            push(45,62,0);
            e(0,0,33,21+2*a,W);l("M-20 -3 Q-15 2 -10 -3 M5 -3 Q12 2 16 -3");
            dot(-3,6,4,3+a,K);dot(-20,4,5,2,P);pop();
            push(66,35+8*b,-9);e(0,0,10+4*a,10+4*a,B);dot(-3,-3,2,2,W);pop();
            push(34,25+3*a,11*b);l("M-6 -5 L5 -5 L-5 5 L6 5");pop();break;
        case 42:
            push(50+6*a,45+6*b,8*a);
            p("M-9 13 L-20 35 L20 35 L9 13Z",Y);
            e(0,-4,22,23,B);e(0,-4,14,12,G);eyes(0,-5,6,blink);
            e(0,8,34,11,V);
            for(int k=0;k<3;k++)dot(19*(k-1),9,4,3,(int)(t*6/PI)%3==k?Y:W);
            pop();break;
        case 43:
            e(50,41,27,24,Y);eyes(50,38,12,blink);p("M42 46 L50 42 L57 46 L50 51Z",O);
            p("M23 63 L26 78 Q50 92 74 78 L77 63Z",R);e(50,63,27,7,W);
            for(int i=-1;i<=1;i+=2){
                push(50+30*i,54,i*(51+47*a*i));l("M0 0 L0 19");e(0,19,4,4,Y);e(0,0,6,7,Y);pop();
            }break;
        case 44:
            push(49+3*a,44+3*b,18+6*a);
            push(0,20,4*b);e(0,8,9,12+4*a,O);dot(0,8,4,8+b*4,Y);pop();
            p("M-15 2 L-27 18 L-12 16 L13 16 L27 18 L15 1Z",R);
            e(0,-2,21,27,K);e(0,3,17,19,W);
            eyes(0,-1,8,blink);p("M-5 5 L0 3 L5 5 L0 9Z",Y);pop();
            star(16,30,35*a);star(80,69,35*b);break;
        }
    }
    private static final int[] scales={0xff9852,0x74ded6,0xffbc42,0xff97aa,0xb095ff,
        0x80d8ff,0xf86f53,0x76df9b,0xf79cc5,0x86c8ff,0xffb649,0x7de4dc,0xeba7f9,
        0xff7658,0xffc057,0x82d0fa,0xa7d96b,0xff9b6c,0x93b5ff,0xf881b1};
    // Pudding puffers, facing the viewer. The mouth, fins and props have separate clocks.
    private void puffer(int n,double t){
        float a=(float)sin(t*3),b=(float)cos(t*3),c=(float)sin(t*6),z=(float)cos(t*2);
        int color=scales[n];
        float y=55+3*b,angle=4*a;
        switch(n){
            case 3:angle=12*a;break;
            case 4:angle=360*(float)(t/(PI*2));y=50;break;
            case 7:y=57-10*abs(a);break;
            case 9:angle=14*b;break;
            case 13:angle=9*c;break;
            case 17:y=55+5*c;break;
        }
        push(50,y,angle);
        if(n==5)e(0,0,38,36,0xd4f6ff);
        if(n==8){push(0,-26,20*a);l("M0 0 Q1 -14 17 -13");e(17,-12,5,5,Y);pop();}
        if(n==12){push(0,-27,12*a);p("M0 4 Q-26 -13 -17 -15 Q-5 -16 0 0 Q6 -22 18 -13 Q22 -5 0 4Z",G);pop();}
        for(int s=-1;s<=1;s+=2){
            push(25*s,2,s*(26*a+7*c)+b*11);
            e(9*s,0,8,10,n==4?P:O);
            l(s==1?"M9 0 L14 -2":"M-9 0 L-14 -2");pop();
        }
        float belly=n==2?4*a:1.2f*b;
        e(0,0,32+belly,27+belly,color);
        dot(0,11+belly,23+belly,13,W);
        dot(-12,-18-belly,6,2,W);dot(-21,-14,2,2,W);
        if(n==2)for(int i=0;i<5;i++){
            push(0,0,-64+i*32);e(0,-27-belly,2.3f,4,Y);pop();
        }
        if(n==10){p("M-18 -21 L-21 -36 L-9 -30 L0 -41 L8 -30 L20 -36 L17 -21Z",Y);dot(0,-29,4,4,R);}
        if(n==6){p("M-17 -22 C-33 -30 -19 -43 -10 -37 Q0 -47 9 -37 C24 -44 33 -27 16 -21 L15 -16 L-14 -16Z",W);l("M-12 -23 L13 -23");}
        if(n==3||n==19){
            push(-12,-24,10*c);
            p("M0 0 Q-22 -19 -15 5 Q-11 10 0 0 Q18 12 16 -6 Q12 -13 0 0Z",n==3?R:V);e(0,0,4,4,Y);pop();
        }
        for(int s=-1;s<=1;s+=2){
            dot(20*s,5,6,3,P);
            if(n==1||n==14||n==19||z>.975){
                push(14*s,-3,0);l(n==14?"M-5 0 Q0 6 5 0":"M-5 0 Q0 -6 5 0");pop();
            }else{
                e(14*s,-4,6,7,W);
                dot(13*s+(n==11?3*a:1.2f*a),-3,3.4f,4,K);
                dot(13*s+(n==11?3*a:1.2f*a)-1,-5,1,1,W);
            }
        }
        e(0,5,7,4.2f+1.4f*c,O);
        dot(0,5,3,1.7f+1.4f*c,K);
        switch(n){
            case 0:
                for(int i=0;i<2;i++){
                    float f=(float)((t/PI+i*.5)%1);
                    e(7+24*f,1-39*f,2+3*f,2+3*f,B);
                }break;
            case 1:
                push(0,-25,9*b);p("M-17 4 Q-13 -21 15 -7 L23 4 Q9 0 -17 4Z",V);e(23,4,4,4,W);pop();
                e(6,9,6+4*a,6+4*a,0xc0f5fe);break;
            case 3:star(29,-24,40*b);break;
            case 4:break;
            case 5:
                push(0,-8,20*a);l("M0 -18 L0 -24");e(0,-27,5,5,R);pop();dot(-27,-19,3,5,W);break;
            case 6:
                push(15,16,30*b);p("M-18 0 L17 0 Q12 18 -12 15Z",R);e(0,-1,14,4,W);pop();break;
            case 7:
                p("M-29 -13 Q0 -26 30 -12 L30 -18 Q0 -33 -28 -20Z",R);
                for(int s=-1;s<=1;s+=2)e(s*24,7+s*7*a,10,10,R);break;
            case 8:dot(17-5*a,-38,2+1.3f*b,2+1.3f*b,W);break;
            case 9:
                p("M-31 -4 Q-34 -44 0 -35 Q29 -36 31 -6 L27 -5 Q25 -33 0 -30 Q-28 -37 -26 -3Z",K);
                for(int s=-1;s<=1;s+=2)e(29*s,-3,6,11,V);
                push(26,-28+5*a,9);l("M0 0 L0 -9 L6 -7");e(-3,0,3,2,Y);pop();break;
            case 10:star(30,-20,40*b);break;
            case 11:
                push(0,-30,0);l("M0 5 L0 -4");push(0,-4,0);e(0,0,5+14*abs(c),3,R);pop();e(0,0,4,4,Y);pop();break;
            case 12:dot(0,7,3,3+2*b,P);break;
            case 13:
                for(int s=-1;s<=1;s+=2){push(22*s,10,20*s);l("M0 0 L0 12");e(0,12,5,4,Y);pop();}
                e(0,-22,14,6,K);e(0,-27,8,7,K);break;
            case 14:
                push(0,18+2*b,0);p("M-19 -4 L19 -4 Q13 12 -12 11Z",P);
                e(0,-5,18,4,0xbb684a);l("M-6 -3 L-13 -18");pop();break;
            case 15:
                p("M-26 -9 Q-23 -17 0 -11 Q26 -16 26 -6 Q25 10 6 1 L0 -3 Q-24 10 -26 -9Z",K);
                dot(-15+5*a,-7,5,1.5f,W);dot(12+5*a,-7,5,1.5f,W);break;
            case 16:
                push(0,-27,10*b);p("M-30 4 L0 -15 L29 4Z",Y);l("M-12 3 L0 -14 L10 3");pop();
                push(0,13,27*a);e(0,0,18,5,G);l("M-16 0 L14 0");pop();break;
            case 17:
                push(0,-22,0);e(0,-5,23,9,B);e(0,0,27,4,Y);pop();
                e(0,18,28,8,O);dot(0,16,19,4,W);break;
            case 18:
                push(0,-25,10*a);p("M-18 4 Q-13 -3 1 -19 L14 2Z",V);e(0,2,22,4,V);dot(2,-8,3,3,Y);pop();
                push(22,6,24*b);l("M0 14 L0 -13");star(0,-15,45*a);pop();break;
            case 19:
                push(0,12+3*b,7*a);p("M0 14 C-33 -7 -9 -19 0 -7 C10 -21 30 -5 0 14Z",R);pop();break;
        }
        pop();
    }
}
