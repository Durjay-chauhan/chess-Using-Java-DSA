import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

@SuppressWarnings("serial")
public class Chess extends JFrame {

    // ══ ENUMS ══════════════════════════════════════════════════════
    enum Type  { EMPTY, PAWN, ROOK, KNIGHT, BISHOP, QUEEN, KING }
    enum Color { NONE, WHITE, BLACK }

    // ══ PIECE ══════════════════════════════════════════════════════
    static class Piece {
        Type type; Color color; boolean hasMoved;
        Piece()               { type=Type.EMPTY; color=Color.NONE;  hasMoved=false; }
        Piece(Type t,Color c) { type=t;          color=c;           hasMoved=false; }
        Piece(Piece p)        { type=p.type;     color=p.color;     hasMoved=p.hasMoved; }
    }

    // ══ MOVE ═══════════════════════════════════════════════════════
    static class Move {
        int fr,fc,tr,tc; Type promoteTo=Type.QUEEN;
        Move(int fr,int fc,int tr,int tc){this.fr=fr;this.fc=fc;this.tr=tr;this.tc=tc;}
    }

    // ══ BOARD LOGIC ════════════════════════════════════════════════
    static class Board {
        Piece[][] sq=new Piece[8][8];
        Color turn=Color.WHITE;
        int epCol=-1,epRow=-1;
        boolean wKM,bKM,wKSR,wQSR,bKSR,bQSR;
        String message="";

        static class State {
            Piece[][] squares=new Piece[8][8];
            Color turn;
            int epCol,epRow;
            boolean wKM,bKM,wKSR,wQSR,bKSR,bQSR;
            String message;

            State(Board board){
                for(int r=0;r<8;r++)for(int c=0;c<8;c++)squares[r][c]=new Piece(board.sq[r][c]);
                turn=board.turn;epCol=board.epCol;epRow=board.epRow;
                wKM=board.wKM;bKM=board.bKM;wKSR=board.wKSR;wQSR=board.wQSR;
                bKSR=board.bKSR;bQSR=board.bQSR;message=board.message;
            }
        }

        Board(){for(int r=0;r<8;r++)for(int c=0;c<8;c++)sq[r][c]=new Piece();setup();}

        void setup(){
            Type[] back={Type.ROOK,Type.KNIGHT,Type.BISHOP,Type.QUEEN,Type.KING,Type.BISHOP,Type.KNIGHT,Type.ROOK};
            for(int c=0;c<8;c++){sq[0][c]=new Piece(back[c],Color.WHITE);sq[1][c]=new Piece(Type.PAWN,Color.WHITE);sq[6][c]=new Piece(Type.PAWN,Color.BLACK);sq[7][c]=new Piece(back[c],Color.BLACK);}
        }

        State snapshot(){return new State(this);}
        void restore(State state){
            for(int r=0;r<8;r++)for(int c=0;c<8;c++)sq[r][c]=new Piece(state.squares[r][c]);
            turn=state.turn;epCol=state.epCol;epRow=state.epRow;
            wKM=state.wKM;bKM=state.bKM;wKSR=state.wKSR;wQSR=state.wQSR;
            bKSR=state.bKSR;bQSR=state.bQSR;message=state.message;
        }
        boolean inB(int r,int c){return r>=0&&r<8&&c>=0&&c<8;}
        Color opp(Color c){return c==Color.WHITE?Color.BLACK:Color.WHITE;}

        int[] kingPos(Color c){
            for(int r=0;r<8;r++)for(int col=0;col<8;col++)if(sq[r][col].type==Type.KING&&sq[r][col].color==c)return new int[]{r,col};
            return null;
        }

        boolean attackedBy(int r,int c,Color att){
            int pd=(att==Color.WHITE)?-1:1;
            for(int dc:new int[]{-1,1}){int pr=r+pd,pc=c+dc;if(inB(pr,pc)&&sq[pr][pc].type==Type.PAWN&&sq[pr][pc].color==att)return true;}
            for(int[] d:new int[][]{{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}}){int nr=r+d[0],nc=c+d[1];if(inB(nr,nc)&&sq[nr][nc].type==Type.KNIGHT&&sq[nr][nc].color==att)return true;}
            for(int[] d:new int[][]{{0,1},{0,-1},{1,0},{-1,0}}){for(int i=1;i<8;i++){int nr=r+d[0]*i,nc=c+d[1]*i;if(!inB(nr,nc))break;if(sq[nr][nc].type!=Type.EMPTY){if(sq[nr][nc].color==att&&(sq[nr][nc].type==Type.ROOK||sq[nr][nc].type==Type.QUEEN))return true;break;}}}
            for(int[] d:new int[][]{{1,1},{1,-1},{-1,1},{-1,-1}}){for(int i=1;i<8;i++){int nr=r+d[0]*i,nc=c+d[1]*i;if(!inB(nr,nc))break;if(sq[nr][nc].type!=Type.EMPTY){if(sq[nr][nc].color==att&&(sq[nr][nc].type==Type.BISHOP||sq[nr][nc].type==Type.QUEEN))return true;break;}}}
            for(int dr=-1;dr<=1;dr++)for(int dc=-1;dc<=1;dc++){if(dr==0&&dc==0)continue;int nr=r+dr,nc=c+dc;if(inB(nr,nc)&&sq[nr][nc].type==Type.KING&&sq[nr][nc].color==att)return true;}
            return false;
        }

        boolean inCheck(Color c){int[] k=kingPos(c);return k!=null&&attackedBy(k[0],k[1],opp(c));}

        boolean pathClear(int fr,int fc,int tr,int tc){
            int dr=tr-fr,dc=tc-fc,sr=Integer.signum(dr),sc=Integer.signum(dc),steps=Math.max(Math.abs(dr),Math.abs(dc));
            for(int i=1;i<steps;i++)if(sq[fr+sr*i][fc+sc*i].type!=Type.EMPTY)return false;return true;
        }

        boolean pseudoLegal(Move m){
            int fr=m.fr,fc=m.fc,tr=m.tr,tc=m.tc;
            if(!inB(fr,fc)||!inB(tr,tc))return false;
            Piece p=sq[fr][fc];
            if(p.type==Type.EMPTY||p.color!=turn||sq[tr][tc].color==turn||sq[tr][tc].type==Type.KING||(fr==tr&&fc==tc))return false;
            int dr=tr-fr,dc=tc-fc;
            return switch(p.type){
                case PAWN ->{int dir=(p.color==Color.WHITE)?1:-1,startRow=(p.color==Color.WHITE)?1:6;
                    if(dc==0){
                        if(dr==dir&&sq[tr][tc].type==Type.EMPTY)yield true;
                        if(dr==2*dir&&fr==startRow&&!p.hasMoved&&sq[fr+dir][fc].type==Type.EMPTY&&sq[tr][tc].type==Type.EMPTY)yield true;
                    }
                    if(Math.abs(dc)==1&&dr==dir){
                        if(sq[tr][tc].color!=Color.NONE&&sq[tr][tc].color!=turn)yield true;
                        Piece captured=sq[fr][tc];
                        if(tc==epCol&&tr==epRow&&sq[tr][tc].type==Type.EMPTY&&captured.type==Type.PAWN&&captured.color==opp(turn))yield true;
                    }
                    yield false;}
                case ROOK   -> (dr==0||dc==0)&&pathClear(fr,fc,tr,tc);
                case KNIGHT -> (Math.abs(dr)==2&&Math.abs(dc)==1)||(Math.abs(dr)==1&&Math.abs(dc)==2);
                case BISHOP -> Math.abs(dr)==Math.abs(dc)&&pathClear(fr,fc,tr,tc);
                case QUEEN  -> ((dr==0||dc==0)||(Math.abs(dr)==Math.abs(dc)))&&pathClear(fr,fc,tr,tc);
                case KING   ->{if(Math.abs(dr)<=1&&Math.abs(dc)<=1)yield true;
                    if(dr==0&&Math.abs(dc)==2&&fc==4){if(inCheck(turn))yield false;
                        boolean km=(turn==Color.WHITE)?wKM:bKM;if(km)yield false;
                        int rookCol=dc==2?7:0;Piece rook=sq[fr][rookCol];
                        if(rook.type!=Type.ROOK||rook.color!=turn||rook.hasMoved)yield false;
                        if(dc==2){boolean rm=(turn==Color.WHITE)?wKSR:bKSR;if(rm)yield false;if(sq[fr][fc+1].type!=Type.EMPTY||sq[fr][fc+2].type!=Type.EMPTY)yield false;yield!attackedBy(fr,fc+1,opp(turn))&&!attackedBy(fr,fc+2,opp(turn));}
                        else{boolean rm=(turn==Color.WHITE)?wQSR:bQSR;if(rm)yield false;if(sq[fr][fc-1].type!=Type.EMPTY||sq[fr][fc-2].type!=Type.EMPTY||sq[fr][fc-3].type!=Type.EMPTY)yield false;yield!attackedBy(fr,fc-1,opp(turn))&&!attackedBy(fr,fc-2,opp(turn));}}
                    yield false;}
                default -> false;
            };
        }

        void applyRaw(Move m){
            int fr=m.fr,fc=m.fc,tr=m.tr,tc=m.tc;Piece p=sq[fr][fc];Piece captured=sq[tr][tc];
            boolean isEP=p.type==Type.PAWN&&tc==epCol&&tr==epRow&&captured.type==Type.EMPTY;
            boolean isCastle=p.type==Type.KING&&Math.abs(tc-fc)==2;
            epCol=-1;epRow=-1;
            sq[tr][tc]=new Piece(p);sq[tr][tc].hasMoved=true;sq[fr][fc]=new Piece();
            if(isEP)sq[fr][tc]=new Piece();
            if(isCastle){if(tc==fc+2){sq[tr][tc-1]=new Piece(sq[tr][7]);sq[tr][7]=new Piece();sq[tr][tc-1].hasMoved=true;}else{sq[tr][tc+1]=new Piece(sq[tr][0]);sq[tr][0]=new Piece();sq[tr][tc+1].hasMoved=true;}}
            if(p.type==Type.PAWN&&Math.abs(tr-fr)==2){epCol=tc;epRow=fr+(tr-fr)/2;}
            if(p.type==Type.PAWN&&(tr==7||tr==0))sq[tr][tc].type=m.promoteTo;
            if(p.type==Type.KING){if(p.color==Color.WHITE)wKM=true;else bKM=true;}
            if(p.type==Type.ROOK){
                if(p.color==Color.WHITE&&fr==0){if(fc==7)wKSR=true;if(fc==0)wQSR=true;}
                if(p.color==Color.BLACK&&fr==7){if(fc==7)bKSR=true;if(fc==0)bQSR=true;}
            }
            if(captured.type==Type.ROOK){
                if(captured.color==Color.WHITE&&tr==0){if(tc==7)wKSR=true;if(tc==0)wQSR=true;}
                if(captured.color==Color.BLACK&&tr==7){if(tc==7)bKSR=true;if(tc==0)bQSR=true;}
            }
            turn=opp(turn);
        }

        boolean legalMove(Move m){
            if(!pseudoLegal(m))return false;
            State state=snapshot();applyRaw(m);
            boolean ok=!inCheck(opp(turn));restore(state);return ok;
        }

        boolean hasLegalMoves(Color c){
            Color sv=turn;turn=c;
            for(int fr=0;fr<8;fr++)for(int fc=0;fc<8;fc++){if(sq[fr][fc].color!=c)continue;for(int tr=0;tr<8;tr++)for(int tc=0;tc<8;tc++){Move m=new Move(fr,fc,tr,tc);if(legalMove(m)){turn=sv;return true;}}}
            turn=sv;return false;
        }

        List<int[]> legalDests(int r,int c){
            List<int[]> out=new ArrayList<>();if(sq[r][c].color!=turn)return out;
            for(int tr=0;tr<8;tr++)for(int tc=0;tc<8;tc++){Move m=new Move(r,c,tr,tc);if(legalMove(m))out.add(new int[]{tr,tc});}
            return out;
        }

        boolean tryMove(Move m){
            if(!pseudoLegal(m)){message="Illegal move.";return false;}
            State state=snapshot();
            applyRaw(m);
            if(inCheck(opp(turn))){restore(state);message="Move leaves king in check!";return false;}
            boolean check=inCheck(turn),moves=hasLegalMoves(turn);
            if(check&&!moves)message=(opp(turn)==Color.WHITE?"White":"Black")+" wins by checkmate!";
            else if(!check&&!moves)message="Draw by stalemate.";
            else if(insufficientMaterial())message="Draw by insufficient material.";
            else if(check)message=(turn==Color.WHITE?"White":"Black")+" is in check!";
            else message="";
            return true;
        }

        boolean insufficientMaterial(){
            List<int[]> minorPieces=new ArrayList<>();
            for(int r=0;r<8;r++)for(int c=0;c<8;c++){
                Type type=sq[r][c].type;
                if(type==Type.PAWN||type==Type.ROOK||type==Type.QUEEN)return false;
                if(type==Type.BISHOP||type==Type.KNIGHT)minorPieces.add(new int[]{r,c,type.ordinal()});
            }
            if(minorPieces.size()<2)return true;
            if(minorPieces.size()!=2)return false;
            int[] a=minorPieces.get(0),b=minorPieces.get(1);
            return a[2]==Type.BISHOP.ordinal()&&b[2]==Type.BISHOP.ordinal()&&(a[0]+a[1])%2==(b[0]+b[1])%2;
        }

        boolean isGameOver(){return message.contains("checkmate")||message.startsWith("Draw");}
    }

    // ══ DESIGN CONSTANTS ══════════════════════════════════════════
    static final int PREF_CELL=80, PREF_BSZ=PREF_CELL*8;

    static final java.awt.Color C_BG     = c(18,14,10);
    static final java.awt.Color C_SIDE   = c(24,19,13);
    static final java.awt.Color C_LSQR   = c(240,217,181);
    static final java.awt.Color C_DSQR   = c(181,136,99);
    static final java.awt.Color C_SEL    = c(255,215,0,170);
    static final java.awt.Color C_LEGAL  = c(60,200,100,120);
    static final java.awt.Color C_LAST   = c(255,200,60,90);
    static final java.awt.Color C_CHECK  = c(220,50,50,200);
    static final java.awt.Color C_TEXT   = c(230,215,190);
    static final java.awt.Color C_ACCENT = c(197,160,100);
    static final java.awt.Color C_BTN    = c(50,38,25);
    static final java.awt.Color C_BTNHOV = c(72,55,35);
    static final java.awt.Color C_BORDER = c(100,75,45);

    static java.awt.Color c(int r,int g,int b){return new java.awt.Color(r,g,b);}
    static java.awt.Color c(int r,int g,int b,int a){return new java.awt.Color(r,g,b,a);}

    // ══ STATE ═════════════════════════════════════════════════════
    Board board=new Board();
    int selR=-1,selC=-1;
    List<int[]> legal=new ArrayList<>();
    int lFR=-1,lFC=-1,lTR=-1,lTC=-1;
    List<String> moveLog=new ArrayList<>();
    Deque<GameSnapshot> history=new ArrayDeque<>();
    boolean flipped=false;

    BoardPanel bp;
    JLabel statusLbl,turnLbl;
    JTextArea moveTxt;
    JButton undoBtn;

    static class GameSnapshot {
        Board.State boardState;
        int lFR,lFC,lTR,lTC,logSize;

        GameSnapshot(Board.State boardState,int lFR,int lFC,int lTR,int lTC,int logSize){
            this.boardState=boardState;this.lFR=lFR;this.lFC=lFC;this.lTR=lTR;this.lTC=lTC;this.logSize=logSize;
        }
    }

    // ══ PIECE DRAWING ═════════════════════════════════════════════
    void drawPiece(Graphics2D g2,Piece p,int px,int py,int cell){
        if(p.type==Type.EMPTY)return;
        boolean isW=p.color==Color.WHITE;
        java.awt.Color fill  =isW?c(255,252,245):c(28,20,12);
        java.awt.Color stroke=isW?c(150,115,70) :c(210,175,125);
        int s=cell-10, cx=px+5+s/2, cy=py+5+s/2;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        // shadow
        g2.setColor(c(0,0,0,70));
        fillShape(g2,p.type,cx+2,cy+3,s,isW,true);
        // body
        g2.setColor(fill);
        fillShape(g2,p.type,cx,cy,s,isW,false);
        // outline
        g2.setColor(stroke);
        g2.setStroke(new BasicStroke(1.8f));
        outlineShape(g2,p.type,cx,cy,s);
        // inner highlight
        if(isW){g2.setColor(c(255,255,255,80));g2.setStroke(new BasicStroke(1f));innerHL(g2,p.type,cx,cy,s);}
        else   {g2.setColor(c(255,255,255,28));g2.setStroke(new BasicStroke(1f));innerHL(g2,p.type,cx,cy,s);}
    }

    // overload for backward-compat calls without isW / isShadow
    void fillShape(Graphics2D g2,Type t,int cx,int cy,int s){
        fillShape(g2,t,cx,cy,s,true,false);
    }

    void fillShape(Graphics2D g2,Type t,int cx,int cy,int s,boolean isW,boolean isShadow){
        java.awt.Color savedColor=g2.getColor();
        switch(t){

            // ── PAWN  (Staunton-style: base plinth + tapered stem + collar + sphere head) ──
            case PAWN -> {
                int baseW = s*11/18, baseH = s/8;
                int stemBW= s*6/18,  stemTW= s*4/18, stemH = s*13/30;
                int colW  = s*7/18,  colH  = s/10;
                int headRx= s*14/70, headRy= s*16/70;

                // --- base plinth ---
                g2.fillRoundRect(cx-baseW/2, cy+s*20/56, baseW, baseH, 8, 8);

                // --- tapered stem (trapezoid) ---
                int stemTop  = cy + s*20/56;
                int stemBot  = cy + s*20/56 + baseH;        // sits on base
                int stemY0   = stemTop - stemH;              // top of stem
                int[] stemX  = { cx-stemBW/2, cx+stemBW/2, cx+stemTW/2, cx-stemTW/2 };
                int[] stemY2 = { stemBot-2,   stemBot-2,   stemY0,       stemY0 };
                g2.fillPolygon(stemX, stemY2, 4);

                // --- collar ring ---
                int colY = stemY0 - colH/2;
                g2.fillRoundRect(cx-colW/2, colY, colW, colH, 5, 5);

                // --- head sphere ---
                int headTop = colY - headRy*2 + colH/2;
                g2.fillOval(cx-headRx, headTop, headRx*2, headRy*2);

                // --- subtle bottom shading on head (for non-shadow pass) ---
                if(!isShadow){
                    java.awt.Color shade = isW ? c(160,120,60,45) : c(0,0,0,55);
                    g2.setColor(shade);
                    g2.fillOval(cx-headRx*3/4, headTop+headRy, headRx*3/2, headRy*2/3);
                    g2.setColor(savedColor);
                }
            }

            case ROOK->{
                g2.fillRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);
                g2.fillRect(cx-s/5,cy-s/6,s*2/5,s*3/8);
                int bw=s/8,bh=s/7;
                for(int i:new int[]{-1,0,1}){if(i==0)continue;g2.fillRect(cx+i*(bw+bw/2)-bw/2,cy-s/6-bh,bw,bh+2);}
            }
            case KNIGHT->{
                g2.fillRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);
                int[] kx={cx-s/6,cx-s/5,cx-s*3/11,cx+s/12,cx+s/4,cx+s*3/11,cx+s/7,cx+s/12,cx-s/12,cx-s/6};
                int[] ky={cy+s/6,cy-s/8,cy-s*5/14,cy-s*3/8,cy-s/5,cy-s/20,cy+s/6,cy+s/6,cy+s/12,cy+s/6};
                g2.fillPolygon(kx,ky,kx.length);
            }
            case BISHOP->{
                g2.fillRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);
                int[] bx={cx,cx+s*3/14,cx+s/5,cx-s/5,cx-s*3/14};
                int[] by={cy-s*5/14,cy-s/10,cy+s/6,cy+s/6,cy-s/10};
                g2.fillPolygon(bx,by,bx.length);
                g2.fillOval(cx-s/12,cy-s*5/14-s/11,s/6,s/6);
                g2.fillRect(cx-s/6,cy-s/7,s/3,s/14);
            }
            case QUEEN->{
                g2.fillRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);
                int[] qx={cx-s*3/10,cx+s*3/10,cx+s/4,cx-s/4};
                int[] qy={cy+s/6,cy+s/6,cy-s/5,cy-s/5};
                g2.fillPolygon(qx,qy,qx.length);
                int[] pts={cx-s*3/10,cx-s*3/20,cx,cx+s*3/20,cx+s*3/10};
                int[] pth={cy-s/5,cy-s*2/5,cy-s/8,cy-s*2/5,cy-s/5};
                for(int i=0;i<5;i++)g2.fillOval(pts[i]-s/16,pth[i]-s/16,s/8,s/8);
            }
            case KING->{
                g2.fillRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);
                int[] kx={cx-s*3/10,cx+s*3/10,cx+s/4,cx-s/4};
                int[] ky={cy+s/6,cy+s/6,cy-s/5,cy-s/5};
                g2.fillPolygon(kx,ky,kx.length);
                g2.fillRect(cx-s/16,cy-s*5/14,s/8,s*3/10);
                g2.fillRect(cx-s/6,cy-s*5/14+s/12,s/3,s/11);
            }
            default -> {}
        }
    }

    void outlineShape(Graphics2D g2,Type t,int cx,int cy,int s){
        switch(t){

            // ── PAWN outline ──────────────────────────────────────────────
            case PAWN -> {
                int baseW = s*11/18, baseH = s/8;
                int stemBW= s*6/18,  stemTW= s*4/18, stemH = s*13/30;
                int colW  = s*7/18,  colH  = s/10;
                int headRx= s*14/70, headRy= s*16/70;

                int stemTop = cy + s*20/56;
                int stemBot = stemTop + baseH;
                int stemY0  = stemTop - stemH;
                int colY    = stemY0 - colH/2;
                int headTop = colY - headRy*2 + colH/2;

                g2.drawRoundRect(cx-baseW/2, cy+s*20/56, baseW, baseH, 8, 8);
                int[] stemX = { cx-stemBW/2, cx+stemBW/2, cx+stemTW/2, cx-stemTW/2 };
                int[] stemY2= { stemBot-2,   stemBot-2,   stemY0,       stemY0 };
                g2.drawPolygon(stemX, stemY2, 4);
                g2.drawRoundRect(cx-colW/2, colY, colW, colH, 5, 5);
                g2.drawOval(cx-headRx, headTop, headRx*2, headRy*2);
            }

            case ROOK->{g2.drawRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);g2.drawRect(cx-s/5,cy-s/6,s*2/5,s*3/8);}
            case KNIGHT->{g2.drawRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);}
            case BISHOP->{g2.drawOval(cx-s/12,cy-s*5/14-s/11,s/6,s/6);g2.drawRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4);}
            case QUEEN->{ g2.drawRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4); }
            case KING->{ g2.drawRoundRect(cx-s*2/7,cy+s/6,s*4/7,s/4,4,4); }
            default -> {}
        }
    }

    void innerHL(Graphics2D g2,Type t,int cx,int cy,int s){
        switch(t){

            // ── PAWN highlight: arc on head + line on base ────────────────
            case PAWN -> {
                int headRx= s*14/70, headRy= s*16/70;
                int baseW = s*11/18, baseH = s/8;
                int stemBW= s*6/18,  stemH = s*13/30;
                int stemTop = cy + s*20/56;
                int stemY0  = stemTop - stemH;
                int colH    = s/10;
                int colY    = stemY0 - colH/2;
                int headTop = colY - headRy*2 + colH/2;

                // arc highlight near top-left of head sphere
                g2.drawArc(cx - headRx*3/4,
                           headTop + headRy/5,
                           headRx*3/2,
                           headRy*3/4,
                           25, 130);

                // short highlight on base top edge
                g2.drawLine(cx - baseW/3,
                            cy + s*20/56 + 3,
                            cx + baseW/3,
                            cy + s*20/56 + 3);

                // thin highlight on left side of stem
                g2.drawLine(cx - stemBW/2 + 3, stemY0 + 4,
                            cx - stemBW/3 + 2, stemTop - baseH/2);
            }

            case ROOK->g2.drawLine(cx-s/8,cy-s/10,cx+s/8,cy-s/10);
            case BISHOP->g2.drawLine(cx-s/10,cy-s/8,cx+s/10,cy-s/8);
            case QUEEN->g2.drawArc(cx-s/8,cy-s/4,s/4,s/8,10,160);
            case KING->g2.drawLine(cx-s/10,cy-s/10,cx+s/10,cy-s/10);
            default->{}
        }
    }

    // ══ BOARD PANEL ═══════════════════════════════════════════════
    @SuppressWarnings("serial")
    class BoardPanel extends JPanel {
        BoardPanel(){
            setPreferredSize(new Dimension(PREF_BSZ+46,PREF_BSZ+36));
            setOpaque(false);setFocusable(true);
            setToolTipText("Click a piece, then click a highlighted square. Right-click to cancel selection.");
            getAccessibleContext().setAccessibleName("Chess board");
        }

        int cellSize(){return Math.max(24,Math.min((getWidth()-46)/8,(getHeight()-36)/8));}
        int boardSize(){return cellSize()*8;}
        int boardX(){return (getWidth()-boardSize())/2;}
        int boardY(){return Math.max(8,(getHeight()-boardSize()-18)/2);}

        @Override protected void paintComponent(Graphics g){
            super.paintComponent(g);
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);

            int cell=cellSize(),bsz=boardSize(),ox=boardX(),oy=boardY();

            g2.setColor(c(0,0,0,140));
            g2.fillRoundRect(ox-6,oy-6,bsz+16,bsz+16,10,10);
            g2.setColor(C_BORDER);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(ox-2,oy-2,bsz+4,bsz+4,6,6);

            boolean kingInCheck=board.inCheck(board.turn);

            for(int r=0;r<8;r++){
                for(int c=0;c<8;c++){
                    int viewRow=flipped?r:7-r,viewCol=flipped?7-c:c;
                    int px=ox+viewCol*cell,py=oy+viewRow*cell;
                    boolean light=(r+c)%2==0;
                    g2.setColor(light?C_LSQR:C_DSQR);
                    g2.fillRect(px,py,cell,cell);

                    if((r==lFR&&c==lFC)||(r==lTR&&c==lTC)){g2.setColor(C_LAST);g2.fillRect(px,py,cell,cell);}
                    if(r==selR&&c==selC){g2.setColor(C_SEL);g2.fillRect(px,py,cell,cell);}
                    if(board.sq[r][c].type==Type.KING&&board.sq[r][c].color==board.turn&&kingInCheck){
                        g2.setColor(C_CHECK);g2.fillRect(px,py,cell,cell);}

                    boolean isLegal=false;
                    for(int[] d:legal)if(d[0]==r&&d[1]==c){isLegal=true;break;}
                    if(isLegal){
                        if(board.sq[r][c].type!=Type.EMPTY){
                            g2.setColor(C_LEGAL);g2.setStroke(new BasicStroke(4.5f));
                            g2.drawOval(px+4,py+4,cell-8,cell-8);g2.setStroke(new BasicStroke(1f));
                        } else {
                            g2.setColor(C_LEGAL);int d2=cell/4;g2.fillOval(px+d2,py+d2,d2*2,d2*2);
                        }
                    }

                    if(board.sq[r][c].type!=Type.EMPTY)drawPiece(g2,board.sq[r][c],px,py,cell);
                }
            }

            g2.setFont(new Font("Serif",Font.BOLD,Math.max(10,cell/7)));
            g2.setColor(C_ACCENT);
            for(int viewCol=0;viewCol<8;viewCol++){
                int c=flipped?7-viewCol:viewCol;
                String file=String.valueOf((char)('a'+c));
                g2.drawString(file,ox+viewCol*cell+cell/2-3,oy+bsz+16);
            }
            for(int viewRow=0;viewRow<8;viewRow++){
                int r=flipped?viewRow:7-viewRow;
                g2.drawString(String.valueOf(r+1),ox-18,oy+viewRow*cell+cell/2+5);
            }
            g2.dispose();
        }
    }

    // ══ STYLED BUTTON ═════════════════════════════════════════════
    JButton mkBtn(String txt){
        JButton b=new JButton(txt){
            boolean hov=false;
            {addMouseListener(new MouseAdapter(){
                public void mouseEntered(MouseEvent e){hov=true;repaint();}
                public void mouseExited(MouseEvent e){hov=false;repaint();}
            });}
            @Override protected void paintComponent(Graphics g){
                Graphics2D g2=(Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                boolean active=hov||getModel().isPressed();
                g2.setColor(isEnabled()?(active?C_BTNHOV:C_BTN):c(35,30,24));
                g2.fillRoundRect(0,0,getWidth(),getHeight(),10,10);
                g2.setColor(isEnabled()?C_ACCENT:C_BORDER);g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,10,10);
                if(hasFocus()){
                    g2.setColor(c(240,205,135));g2.setStroke(new BasicStroke(2f));
                    g2.drawRoundRect(3,3,getWidth()-7,getHeight()-7,8,8);
                }
                g2.setColor(isEnabled()?C_TEXT:c(105,95,82));g2.setFont(new Font("Serif",Font.BOLD,14));
                FontMetrics fm=g2.getFontMetrics();
                g2.drawString(getText(),(getWidth()-fm.stringWidth(getText()))/2,(getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
        };
        b.setPreferredSize(new Dimension(160,38));b.setBorderPainted(false);b.setContentAreaFilled(false);
        b.setFocusPainted(false);b.setFocusable(true);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ══ CONSTRUCTOR ═══════════════════════════════════════════════
    Chess(){
        super("Chess");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(C_BG);
        setLayout(new BorderLayout(0,0));

        bp=new BoardPanel();
        bp.setBackground(C_BG);
        bp.addMouseListener(new MouseAdapter(){public void mousePressed(MouseEvent e){handleClick(e);}});

        JPanel side=new JPanel();
        side.setBackground(C_SIDE);
        side.setPreferredSize(new Dimension(220,PREF_BSZ+36));
        side.setLayout(new BoxLayout(side,BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(22,16,22,16));

        JLabel title=new JLabel("CHESS");
        title.setFont(new Font("Serif",Font.BOLD,30));
        title.setForeground(C_ACCENT);title.setAlignmentX(0.5f);
        side.add(title);side.add(Box.createVerticalStrut(4));

        JLabel subtitle=new JLabel("Two Player");
        subtitle.setFont(new Font("Serif",Font.ITALIC,13));
        subtitle.setForeground(c(140,110,75));subtitle.setAlignmentX(0.5f);
        side.add(subtitle);side.add(Box.createVerticalStrut(14));

        side.add(mkSep());side.add(Box.createVerticalStrut(14));

        turnLbl=new JLabel("WHITE to move");
        turnLbl.setFont(new Font("Serif",Font.BOLD,15));
        turnLbl.setForeground(C_TEXT);turnLbl.setAlignmentX(0.5f);
        side.add(turnLbl);side.add(Box.createVerticalStrut(8));

        statusLbl=new JLabel(" ");
        statusLbl.setFont(new Font("Serif",Font.ITALIC,12));
        statusLbl.setForeground(c(220,170,80));statusLbl.setAlignmentX(0.5f);
        side.add(statusLbl);side.add(Box.createVerticalStrut(14));

        side.add(mkSep());side.add(Box.createVerticalStrut(12));

        JLabel mhTitle=new JLabel("Move History");
        mhTitle.setFont(new Font("Serif",Font.BOLD,13));
        mhTitle.setForeground(C_ACCENT);mhTitle.setAlignmentX(0.5f);
        side.add(mhTitle);side.add(Box.createVerticalStrut(6));

        moveTxt=new JTextArea();
        moveTxt.setEditable(false);moveTxt.setBackground(C_BTN);moveTxt.setForeground(C_TEXT);
        moveTxt.setFont(new Font("Monospaced",Font.PLAIN,12));
        moveTxt.setBorder(BorderFactory.createEmptyBorder(6,8,6,8));
        JScrollPane scroll=new JScrollPane(moveTxt);
        scroll.setMaximumSize(new Dimension(188,205));scroll.setPreferredSize(new Dimension(188,205));
        scroll.setBorder(BorderFactory.createLineBorder(C_BORDER));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        side.add(scroll);side.add(Box.createVerticalStrut(14));

        undoBtn=mkBtn("Undo Move");
        undoBtn.setAlignmentX(0.5f);undoBtn.setToolTipText("Undo the last move (Ctrl+Z)");
        undoBtn.addActionListener(e->undoMove());
        side.add(undoBtn);side.add(Box.createVerticalStrut(8));

        JButton flipBoard=mkBtn("Flip Board");
        flipBoard.setAlignmentX(0.5f);flipBoard.setToolTipText("Rotate the board (F)");
        flipBoard.addActionListener(e->flipBoard());
        side.add(flipBoard);side.add(Box.createVerticalStrut(8));

        JButton newGame=mkBtn("New Game");
        newGame.setAlignmentX(0.5f);newGame.setToolTipText("Start a new game (Ctrl+N)");
        newGame.addActionListener(e->reset());
        side.add(newGame);side.add(Box.createVerticalStrut(12));
        side.add(mkSep());side.add(Box.createVerticalStrut(10));

        JLabel hint=new JLabel("<html><center style='color:#8a7050'>Click piece · click target<br>Ctrl+Z undo · F flip · Esc cancel</center></html>");
        hint.setAlignmentX(0.5f);hint.setFont(new Font("Serif",Font.ITALIC,11));
        side.add(hint);

        JPanel bw=new JPanel(new BorderLayout());bw.setBackground(C_BG);bw.add(bp,BorderLayout.CENTER);
        add(bw,BorderLayout.CENTER);add(side,BorderLayout.EAST);
        bindKey("control Z","undo",this::undoMove);
        bindKey("control N","newGame",this::reset);
        bindKey("F","flip",this::flipBoard);
        bindKey("ESCAPE","cancel",this::clearSelection);
        updateControls();updateStatus();
        pack();setMinimumSize(getSize());setLocationRelativeTo(null);setResizable(true);
    }

    JSeparator mkSep(){JSeparator s=new JSeparator();s.setForeground(C_BORDER);s.setMaximumSize(new Dimension(188,1));return s;}

    void bindKey(String stroke,String name,Runnable action){
        JRootPane root=getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke),name);
        root.getActionMap().put(name,new AbstractAction(){
            public void actionPerformed(ActionEvent e){action.run();}
        });
    }

    void clearSelection(){
        selR=-1;selC=-1;legal.clear();updateStatus();bp.repaint();
    }

    void flipBoard(){
        flipped=!flipped;clearSelection();
    }

    void undoMove(){
        if(history.isEmpty())return;
        GameSnapshot snapshot=history.pop();
        board.restore(snapshot.boardState);
        lFR=snapshot.lFR;lFC=snapshot.lFC;lTR=snapshot.lTR;lTC=snapshot.lTC;
        while(moveLog.size()>snapshot.logSize)moveLog.remove(moveLog.size()-1);
        selR=-1;selC=-1;legal.clear();
        updateLog();updateStatus();updateControls();bp.repaint();
    }

    void updateControls(){if(undoBtn!=null)undoBtn.setEnabled(!history.isEmpty());}

    String squareName(int r,int c){return ""+(char)('a'+c)+(r+1);}

    String pieceLetter(Type type){
        return switch(type){
            case KING->"K";case QUEEN->"Q";case ROOK->"R";case BISHOP->"B";case KNIGHT->"N";
            default->"";
        };
    }

    String moveNotation(Move move,Piece moving,boolean capture){
        if(moving.type==Type.KING&&Math.abs(move.tc-move.fc)==2)return move.tc>move.fc?"O-O":"O-O-O";
        StringBuilder out=new StringBuilder();
        out.append(pieceLetter(moving.type));
        if(moving.type==Type.PAWN&&capture)out.append((char)('a'+move.fc));
        if(capture)out.append('x');
        out.append(squareName(move.tr,move.tc));
        if(moving.type==Type.PAWN&&(move.tr==0||move.tr==7))out.append('=').append(pieceLetter(move.promoteTo));
        return out.toString();
    }

    // ══ CLICK HANDLER ═════════════════════════════════════════════
    void handleClick(MouseEvent e){
        if(SwingUtilities.isRightMouseButton(e)){clearSelection();return;}
        if(board.isGameOver())return;
        bp.requestFocusInWindow();
        int ox=bp.boardX(),oy=bp.boardY(),bsz=bp.boardSize(),cell=bp.cellSize();
        if(e.getX()<ox||e.getX()>=ox+bsz||e.getY()<oy||e.getY()>=oy+bsz)return;
        int viewCol=(e.getX()-ox)/cell,viewRow=(e.getY()-oy)/cell;
        int c=flipped?7-viewCol:viewCol,r=flipped?viewRow:7-viewRow;

        if(selR==-1){
            if(board.sq[r][c].color==board.turn){selR=r;selC=c;legal=board.legalDests(r,c);}
        } else {
            boolean isLegal=false;
            for(int[] d:legal)if(d[0]==r&&d[1]==c){isLegal=true;break;}

            if(isLegal){
                Move m=new Move(selR,selC,r,c);
                Piece p=new Piece(board.sq[selR][selC]);
                if(p.type==Type.PAWN&&(r==7||r==0))m.promoteTo=askPromotion();
                boolean capture=board.sq[r][c].type!=Type.EMPTY||(p.type==Type.PAWN&&selC!=c);
                String nota=moveNotation(m,p,capture);
                Board.State previous=board.snapshot();
                GameSnapshot gameSnapshot=new GameSnapshot(previous,lFR,lFC,lTR,lTC,moveLog.size());
                if(board.tryMove(m)){
                    history.push(gameSnapshot);lFR=selR;lFC=selC;lTR=r;lTC=c;
                    if(board.message.contains("checkmate"))nota+="#";
                    else if(board.inCheck(board.turn))nota+="+";
                    moveLog.add(nota);updateLog();updateControls();
                }
                selR=-1;selC=-1;legal=new ArrayList<>();
            } else if(board.sq[r][c].color==board.turn){
                selR=r;selC=c;legal=board.legalDests(r,c);
            } else {
                selR=-1;selC=-1;legal=new ArrayList<>();
            }
        }
        updateStatus();bp.repaint();
    }

    // ══ PROMOTION DIALOG ══════════════════════════════════════════
    Type askPromotion(){
        String[] opts={"Queen","Rook","Bishop","Knight"};
        Type[] types={Type.QUEEN,Type.ROOK,Type.BISHOP,Type.KNIGHT};
        JPanel p=new JPanel(new GridLayout(2,2,8,8));p.setBackground(C_SIDE);
        ButtonGroup bg=new ButtonGroup();JRadioButton[] rb=new JRadioButton[4];
        for(int i=0;i<4;i++){rb[i]=new JRadioButton(opts[i],i==0);rb[i].setForeground(C_TEXT);rb[i].setBackground(C_BTN);rb[i].setFont(new Font("Serif",Font.BOLD,14));bg.add(rb[i]);p.add(rb[i]);}
        JOptionPane.showMessageDialog(this,p,"Promote Pawn",JOptionPane.PLAIN_MESSAGE);
        for(int i=0;i<4;i++)if(rb[i].isSelected())return types[i];
        return Type.QUEEN;
    }

    // ══ UI UPDATES ════════════════════════════════════════════════
    void updateLog(){
        StringBuilder sb=new StringBuilder();
        for(int i=0;i<moveLog.size();i+=2){
            sb.append(String.format("%2d. %-9s",i/2+1,moveLog.get(i)));
            if(i+1<moveLog.size())sb.append(moveLog.get(i+1));
            sb.append("\n");
        }
        moveTxt.setText(sb.toString());
        moveTxt.setCaretPosition(moveTxt.getDocument().getLength());
    }

    void updateStatus(){
        if(board.isGameOver()){
            turnLbl.setText("Game Over");
            statusLbl.setText("<html><center>"+board.message+"</center></html>");
            statusLbl.setForeground(c(220,90,70));
        } else {
            boolean wt=board.turn==Color.WHITE;
            turnLbl.setText((wt?"WHITE":"BLACK")+" to move");
            if(board.message.contains("check")){statusLbl.setText("CHECK!");statusLbl.setForeground(c(230,80,60));}
            else if(selR>=0){
                statusLbl.setText("Selected "+squareName(selR,selC)+" | "+legal.size()+" legal move"+(legal.size()==1?"":"s"));
                statusLbl.setForeground(c(220,170,80));
            } else {statusLbl.setText(" ");statusLbl.setForeground(c(220,170,80));}
        }
    }

    void reset(){
        board=new Board();selR=-1;selC=-1;legal=new ArrayList<>();
        lFR=-1;lFC=-1;lTR=-1;lTC=-1;moveLog.clear();history.clear();flipped=false;
        updateLog();updateStatus();updateControls();bp.repaint();
    }

    // ══ MAIN ══════════════════════════════════════════════════════
    public static void main(String[] args){
        SwingUtilities.invokeLater(()->{
            try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}catch(Exception ignored){}
            new Chess().setVisible(true);
        });
    }
}
