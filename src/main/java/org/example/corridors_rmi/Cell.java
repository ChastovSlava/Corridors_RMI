package org.example.corridors_rmi;

import java.io.Serializable;

public class Cell implements Serializable {
    public LineState top = LineState.EMPTY;
    public LineState right = LineState.EMPTY;
    public LineState bottom = LineState.EMPTY;
    public LineState left = LineState.EMPTY;
    public Player owner = Player.NONE;

    public boolean isCompleted() {
        return top != LineState.EMPTY &&
                right != LineState.EMPTY &&
                bottom != LineState.EMPTY &&
                left != LineState.EMPTY;
    }
}