package com.example.expirydatemedicinescanner;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    Button btnscan;
    TextView txtdate, txtscan;
    private static final int REQUEST_IMAGE_CAPTURE = 1;
    private ImageView imageview;
    private Bitmap imageBitmap;
    MediaPlayer expiredaudio, notexpirdeaudio;


    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        imageview = findViewById(R.id.image);
        txtdate = findViewById(R.id.txtdate);
        txtscan = findViewById(R.id.txtscan);
        btnscan = findViewById(R.id.btnscan);
        expiredaudio = MediaPlayer.create(this, R.raw.expired_audio);
        notexpirdeaudio = MediaPlayer.create(this, R.raw.not_expired_audio);
        btnscan.setOnClickListener(v -> dispatchTakePictureIntent());
    }

    @SuppressLint("QueryPermissionsNeeded")
    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        }
    }

    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            Bundle extras = data.getExtras();
            Bitmap imageBitmap = (Bitmap) extras.get("data");
            imageview.setImageBitmap(imageBitmap);

            InputImage image = InputImage.fromBitmap(imageBitmap, 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            Task<Text> result = recognizer.process(image).addOnSuccessListener(new OnSuccessListener<Text>() {
                @Override
                public void onSuccess(Text text) {

                    String Date = text.getText();

                    Pattern exppattern = Pattern.compile("\\bexp|exp date|expiry date|use before\\b", Pattern.CASE_INSENSITIVE);
                    Pattern datepattern = Pattern.compile("(0[1-9]|1[0-2])/([2-9]\\d{3})");
                    Matcher expmatcher = exppattern.matcher(Date);

                    if (expmatcher.find()) {
                        Matcher datematcher = datepattern.matcher(Date);

                        int count = 0;
                        while (datematcher.find()) {
                            count++;

                            if (count == 2) {
                                int month = Integer.parseInt(datematcher.group(1));
                                int year = Integer.parseInt(datematcher.group(2));

                                String formattedDate = String.format(Locale.US, "%02d/%d", month, year);
                                txtdate.setText(formattedDate);

                                Calendar currentDate = Calendar.getInstance();
                                int currentyear = currentDate.get(Calendar.YEAR);
                                int currentmonth = currentDate.get(Calendar.MONTH);
                                boolean isexpired = (year < currentyear) || (year == currentyear && month < currentmonth);

                                if (isexpired) {
                                    txtscan.setText("Medicine is Expired");
                                    txtscan.setTextColor(Color.RED);
                                    expiredaudio.start();
                                } else {
                                    txtscan.setText("Medicine is not Expired");
                                    txtscan.setTextColor(Color.GREEN);
                                    notexpirdeaudio.start();
                                }
                            } else {
                                txtdate.setText("Expiry Date not Found");
                            }
                        }

                    } else {
                        txtdate.setText("EXP keywords not Found");
                    }

                }
            }).addOnFailureListener(e -> {
                Toast.makeText(MainActivity.this, "Try Again!!", Toast.LENGTH_LONG).show();
                txtdate.setText("Not detect the text");
            });
        }
    }
}