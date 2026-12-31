package com.edensilvestre.maganimedia.fragments;


import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.ActionBar;
import androidx.cardview.widget.CardView;
import androidx.core.view.MenuHost;
import androidx.fragment.app.Fragment;

import com.edensilvestre.maganimedia.R;
import com.edensilvestre.maganimedia.activity.MainActivity;

public class AboutFragment extends Fragment {
    public View view;
    private CardView call_card, email_card, website_card, dev_card;


    public AboutFragment() {
    }
    @Override
    public View onCreateView(final LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        view = inflater.inflate(R.layout.fragment_about, container, false);
        getActionBar().setTitle(getString(R.string.nav_title_item8));
        call_card = view.findViewById(R.id.call_card);
        email_card = view.findViewById(R.id.email_card);
        website_card = view.findViewById(R.id.website_card);
        dev_card = view.findViewById(R.id.dev_card);


        call_card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + getActivity().getString(R.string.about_us_contact_text)));
                startActivity(intent);
            }
        });

        email_card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + getActivity().getString(R.string.about_us_email_text)));
                intent.putExtra(Intent.EXTRA_SUBJECT, getActivity().getString(R.string.app_name));
                startActivity(intent);
            }
        });

        website_card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse(getActivity().getString(R.string.about_us_website_text)));
                startActivity(intent);
            }
        });

    return view;
    }

    private ActionBar getActionBar() {
        return ((MainActivity) getActivity()).getSupportActionBar();
    }

}
