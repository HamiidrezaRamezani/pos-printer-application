package com.posprinter.printdemo.printing;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.bumptech.glide.Glide;
import com.posprinter.printdemo.R;

import java.util.ArrayList;
import java.util.List;

public class PrintingDialogFragment extends DialogFragment {

    private OnButtonClickListener listener;

    public interface OnButtonClickListener {
        void onButtonClick(String text, Bitmap bitmap);
    }

    public static PrintingDialogFragment newInstance() {
        return new PrintingDialogFragment();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            listener = (OnButtonClickListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement OnButtonClickListener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.printing_dialog_layout, null);
        builder.setView(dialogView);

        EditText editText = dialogView.findViewById(R.id.edit_text);
        ImageView imageView = dialogView.findViewById(R.id.image_view);
        Button button = dialogView.findViewById(R.id.dialog_button);

        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String enteredText = editText.getText().toString();

                button.setEnabled(false);
                button.setText("Loading...");

                new ConvertTextToImageTask(requireContext(), enteredText, new ConvertTextToImageTask.OnImageCreatedListener() {
                    @Override
                    public void onImageCreated(Bitmap bitmap) {
                        button.setEnabled(true);
                        button.setText("Convert and Save");
                        if (bitmap != null) {
                            Glide.with(requireContext()).load(bitmap).into(imageView);
                            if (listener != null) {
                                listener.onButtonClick(enteredText, bitmap);
                            }
                        } else {
                            Toast.makeText(requireContext(), "Failed to create image", Toast.LENGTH_SHORT).show();
                        }
                    }
                }).execute();
            }
        });

        return builder.create();
    }

    private static class ConvertTextToImageTask extends AsyncTask<Void, Void, Bitmap> {

        private Context context;
        private String text;
        private OnImageCreatedListener listener;
        private static final int MAX_WIDTH = 600; // Maximum width for each line
        private static final int TEXT_SIZE = 46; // Text size in pixels
        private static final int LINE_PADDING = 10; // Padding between lines

        interface OnImageCreatedListener {
            void onImageCreated(Bitmap bitmap);
        }

        public ConvertTextToImageTask(Context context, String text, OnImageCreatedListener listener) {
            this.context = context;
            this.text = text;
            this.listener = listener;
        }

        @Override
        protected Bitmap doInBackground(Void... voids) {
            try {
                return textToBitmap(text);
            } catch (Exception e) {
                e.printStackTrace();
                return null;
            }
        }

        @Override
        protected void onPostExecute(Bitmap bitmap) {
            if (listener != null) {
                listener.onImageCreated(bitmap);
            }
        }

        private Bitmap textToBitmap(String text) {
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(TEXT_SIZE);
            paint.setColor(Color.BLACK);

            String[] originalLines = text.split("\n");
            List<String> lines = new ArrayList<>();
            for (String originalLine : originalLines) {
                lines.addAll(breakTextIntoLines(originalLine, paint, MAX_WIDTH));
            }

            int width = MAX_WIDTH + LINE_PADDING * 2; // Add padding
            int height = calculateImageHeight(lines.size()); // Calculate image height dynamically

            Bitmap image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            canvas.drawColor(Color.WHITE); // Optional: Fill the background with white

            float y = TEXT_SIZE + LINE_PADDING; // Start drawing text from the baseline of the first line
            for (String line : lines) {
                canvas.drawText(line, LINE_PADDING, y, paint);
                y += TEXT_SIZE + LINE_PADDING; // Move to the next line
            }

            return image;
        }

        private List<String> breakTextIntoLines(String text, Paint paint, int maxWidth) {
            List<String> lines = new ArrayList<>();
            int start = 0;
            while (start < text.length()) {
                int end = paint.breakText(text, start, text.length(), true, maxWidth, null);
                lines.add(text.substring(start, start + end));
                start += end;
            }
            return lines;
        }

        private int calculateImageHeight(int numOfLines) {
            int height;
            if (numOfLines <= 2) {
                height = 150;
            } else if (numOfLines <= 6) {
                height = 300;
            } else if (numOfLines <= 12) {
                height = 500;
            } else {
                height = 700;
            }
            return height;
        }
    }
}
