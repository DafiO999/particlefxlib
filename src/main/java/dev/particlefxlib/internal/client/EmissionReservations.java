package dev.particlefxlib.internal.client;

/** Bounded native-submission lifetimes, without per-particle records or stream allocation. */
public final class EmissionReservations {
    private final long[] expires;
    private final int[] counts;
    private int size;

    public EmissionReservations(int capacity) {expires=new long[capacity];counts=new int[capacity];}
    public boolean isEmpty() {return size==0;}
    public void clear() {size=0;}
    public void add(long expiry,int count) {expires[size]=expiry;counts[size++]=count;}

    /** Expiry need not be ordered: different emitters can have different lifetimes. */
    public int expire(long now) {
        int kept=0,live=0;
        for(int i=0;i<size;i++)if(expires[i]>now) {
            expires[kept]=expires[i];counts[kept++]=counts[i];live+=counts[i];
        }
        size=kept;return live;
    }
}
