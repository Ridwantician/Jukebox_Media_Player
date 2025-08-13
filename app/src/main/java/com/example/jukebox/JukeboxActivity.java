package com.example.jukebox;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.util.Xml;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.xmlpull.v1.XmlPullParser;

import java.io.StringReader;

public class JukeboxActivity extends AppCompatActivity {

    private TextView tvStatus, tvTitle, tvArtist, tvUrl, tvElapsed, tvRemaining;
    private ImageButton btnRequest, btnPlay, btnPause;
    private SeekBar seekBar;
    private ImageView imgDisplay;
    private MediaPlayer mediaPlayer;
    private Handler progressHandler = new Handler();
    private Runnable progressRunnable;
    private Animation bounceAnimation;

    //My token is user3699
    private String BASE_URL = "http://mad.mywork.gr/get_song.php?t=user3699";

    //I want to make the color of the image buttons to change depending on the four events.
    private void updateButtonColors(String state) {
        switch (state) {
            case "stopped":
                btnPlay.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnPause.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnRequest.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_green_light));
                break;
            case "requesting":
                btnPlay.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnPause.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnRequest.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                break;
            case "playing":
                btnPlay.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnPause.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_red_light));
                btnRequest.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_green_light));
                break;
            case "paused":
                btnPlay.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_blue_bright));
                btnPause.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.darker_gray));
                btnRequest.setBackgroundTintList(ContextCompat.getColorStateList(this, android.R.color.holo_green_light));
                break;
        }
    }

    // Method to start bounce animation
    private void startBouncing() {
        if (imgDisplay != null && bounceAnimation != null) {
            imgDisplay.startAnimation(bounceAnimation);
        }
    }

    // Method to stop bounce animation
    private void stopBouncing() {
        if (imgDisplay != null) {
            imgDisplay.clearAnimation();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_jukebox);

        // Initializing the views first
        tvStatus = findViewById(R.id.tv_status);
        tvTitle = findViewById(R.id.tv_title_value);
        tvArtist = findViewById(R.id.tv_artist_value);
        tvUrl = findViewById(R.id.tv_url_value);
        tvElapsed = findViewById(R.id.tv_elapsedtime);
        tvRemaining = findViewById(R.id.tv_remainingtime);

        btnRequest = findViewById(R.id.btn_request);
        btnPlay = findViewById(R.id.btn_play);
        btnPause = findViewById(R.id.btn_pause);
        seekBar = findViewById(R.id.seek_bar);
        imgDisplay = findViewById(R.id.img_display);

        // I want to initialize animation after setContentView
        bounceAnimation = AnimationUtils.loadAnimation(this, R.anim.bounce);

        Toast.makeText(this, "Click the request button to play a song", Toast.LENGTH_LONG).show();

        // i want to make sure that only the request button can be clicked when the app is launched.
        btnPlay.setEnabled(false);
        btnPause.setEnabled(false);
        updateButtonColors("stopped");

        //the three buttons take action based on the methods requestSong(),pauseSong() and resumeSong() as defined below
        btnRequest.setOnClickListener(v -> requestSong());
        btnPause.setOnClickListener(v -> pauseSong());
        btnPlay.setOnClickListener(v -> resumeSong());

        // i want to allow user to interact with the seekbar to forward or backward the song
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    // i want to allow the user to be able to request another song even when one song is already playing.
    //The user can request different songs by re-clicking on the request button
    private void requestSong() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            tvStatus.setText("Requesting another song from WebMusic...");
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
            stopBouncing();
        } else {
            tvStatus.setText("Requesting a song from WebMusic...");
            stopBouncing();
        }

        updateButtonColors("requesting");
        setButtonsEnabled(false);

        RequestQueue request = Volley.newRequestQueue(JukeboxActivity.this);
        StringRequest string = new StringRequest(Request.Method.GET, BASE_URL,
                this::parseXML,
                error -> {
                    tvStatus.setText("Error contacting WebMusic");
                    setButtonsEnabled(true);
                    updateButtonColors("stopped");
                    stopBouncing();
                }
        );
    }

    //i am parsing the xml response to extract the title, artist and url
    private void parseXML(String response) {
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(new StringReader(response));
            int eventType = parser.getEventType();

            String title = "", artist = "", url = "";

            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.getName().equals("status")) {
                    parser.next();
                    if (!parser.getText().contains("2-OK")) {
                        tvStatus.setText("Invalid token or failed response.");
                        updateButtonColors("stopped");
                        setButtonsEnabled(true);
                        return;
                    }
                } else if (eventType == XmlPullParser.START_TAG) {
                    switch (parser.getName()) {
                        case "title": parser.next(); title = parser.getText(); break;
                        case "artist": parser.next(); artist = parser.getText(); break;
                        case "url": parser.next(); url = parser.getText(); break;
                    }
                }
                eventType = parser.next();
            }

            tvTitle.setText(title);
            tvArtist.setText(artist);
            tvUrl.setText(url);
            playSong(url);

        } catch (Exception e) {
            e.printStackTrace();
            tvStatus.setText("Parsing error");
            updateButtonColors("stopped");
            setButtonsEnabled(true);
            stopBouncing();
        }
    }

    private void playSong(String url) {
        tvStatus.setText("Song is Playing...........");
        updateButtonColors("playing");
        startBouncing();
        Toast.makeText(this, "Song is Playing. You can pause the song or request another song.", Toast.LENGTH_LONG).show();

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(url);
            mediaPlayer.prepare();
            mediaPlayer.start();

            btnPause.setEnabled(true);
            btnPlay.setEnabled(false);
            btnRequest.setEnabled(true);

            //when the song is playing, i want the seekbar to be moving and the tvElapsed and tvRemaining to be showing the respective time
            int totalDuration = mediaPlayer.getDuration();
            seekBar.setMax(totalDuration);

            progressRunnable = new Runnable() {
                @Override
                public void run() {
                    if (mediaPlayer != null) {
                        int current = mediaPlayer.getCurrentPosition();
                        seekBar.setProgress(current);
                        tvElapsed.setText(formatTime(current));
                        tvRemaining.setText(formatTime(totalDuration - current));
                        progressHandler.postDelayed(this, 500);
                    }
                }
            };
            progressHandler.post(progressRunnable);

            mediaPlayer.setOnCompletionListener(mp -> {
                stopBouncing();
                requestSong();
            });

        } catch (Exception e) {
            e.printStackTrace();
            tvStatus.setText("Failed to play song");
            updateButtonColors("stopped");
            setButtonsEnabled(true);
            stopBouncing();
        }
    }

    //i want to format the time of the song from millisecond to second and minute
    private String formatTime(int milliseconds) {
        int minutes = (milliseconds / 1000) / 60;
        int seconds = (milliseconds / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    //code to pause song
    private void pauseSong() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            tvStatus.setText("Paused (Temporarily Stopped)");
            Toast.makeText(this, "Song is paused. Click the play button to resume the song", Toast.LENGTH_LONG).show();
            updateButtonColors("paused");
            btnPause.setEnabled(false);
            btnPlay.setEnabled(true);
            stopBouncing();
        }
    }

    //code to resume song
    private void resumeSong() {
        if (mediaPlayer != null) {
            mediaPlayer.start();
            tvStatus.setText("Playing..........");
            Toast.makeText(this, "Song is playing.", Toast.LENGTH_LONG).show();
            updateButtonColors("playing");
            btnPause.setEnabled(true);
            btnPlay.setEnabled(false);
            startBouncing();
        }
    }

    private void setButtonsEnabled(boolean enabled) {
        btnRequest.setEnabled(enabled);
        btnPlay.setEnabled(enabled);
        btnPause.setEnabled(enabled);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            stopBouncing();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            startBouncing();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (progressHandler != null && progressRunnable != null) {
            progressHandler.removeCallbacks(progressRunnable);
        }
        stopBouncing();
    }
}