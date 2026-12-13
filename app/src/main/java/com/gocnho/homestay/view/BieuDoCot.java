package com.gocnho.homestay.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import com.gocnho.homestay.R;

import java.util.Locale;

// Biểu đồ cột tự vẽ bằng Canvas, không dùng thư viện ngoài.
// Mỗi cột là doanh thu một ngày: chiều cao tỉ lệ với ngày có doanh thu lớn nhất.
public class BieuDoCot extends View {
    private String[] nhan = new String[0];
    private long[] giaTri = new long[0];

    private Paint butCot;
    private Paint butTruc;
    private Paint butNhan;
    private Paint butGiaTri;

    public BieuDoCot(Context context, AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;

        butCot = new Paint(Paint.ANTI_ALIAS_FLAG);
        butCot.setColor(context.getColor(R.color.chinh));

        butTruc = new Paint(Paint.ANTI_ALIAS_FLAG);
        butTruc.setColor(context.getColor(R.color.vien));
        butTruc.setStrokeWidth(1 * dp);

        butNhan = new Paint(Paint.ANTI_ALIAS_FLAG);
        butNhan.setColor(context.getColor(R.color.chu_phu));
        butNhan.setTextSize(11 * dp);
        butNhan.setTextAlign(Paint.Align.CENTER);

        butGiaTri = new Paint(Paint.ANTI_ALIAS_FLAG);
        butGiaTri.setColor(context.getColor(R.color.chu_chinh));
        butGiaTri.setTextSize(11 * dp);
        butGiaTri.setFakeBoldText(true);
        butGiaTri.setTextAlign(Paint.Align.CENTER);
    }

    // nhan[i] là chữ dưới cột (ví dụ 13/12), giaTri[i] là doanh thu của cột đó.
    public void setDuLieu(String[] nhan, long[] giaTri) {
        this.nhan = nhan;
        this.giaTri = giaTri;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float dp = getResources().getDisplayMetrics().density;
        int soCot = giaTri.length;
        if (soCot == 0) {
            return;
        }

        float trai = 4 * dp;
        float phai = getWidth() - 4 * dp;
        float tren = 20 * dp;
        float day = getHeight() - 22 * dp;

        long lonNhat = 0;
        for (long g : giaTri) {
            if (g > lonNhat) {
                lonNhat = g;
            }
        }

        canvas.drawLine(trai, day, phai, day, butTruc);

        float doRongO = (phai - trai) / soCot;
        float doRongCot = doRongO * 0.55f;
        for (int i = 0; i < soCot; i++) {
            float giua = trai + doRongO * i + doRongO / 2;
            canvas.drawText(nhan[i], giua, day + 16 * dp, butNhan);

            if (giaTri[i] <= 0 || lonNhat == 0) {
                continue;
            }
            float chieuCao = (day - tren) * giaTri[i] / lonNhat;
            canvas.drawRect(giua - doRongCot / 2, day - chieuCao, giua + doRongCot / 2, day, butCot);
            canvas.drawText(rutGon(giaTri[i]), giua, day - chieuCao - 5 * dp, butGiaTri);
        }

        if (lonNhat == 0) {
            canvas.drawText("Chưa có doanh thu trong 7 ngày này", getWidth() / 2f, (tren + day) / 2, butNhan);
        }
    }

    // 690000 -> "690k", 1250000 -> "1,3tr" cho vừa trên đầu cột.
    private String rutGon(long soTien) {
        if (soTien >= 1000000) {
            String so = String.format(Locale.US, "%.1f", soTien / 1000000.0).replace('.', ',');
            if (so.endsWith(",0")) {
                so = so.substring(0, so.length() - 2);
            }
            return so + "tr";
        }
        return (soTien / 1000) + "k";
    }
}
