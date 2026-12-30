import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Footer } from './components/footer/footer';
import { Header } from './components/header/header';
import { PartnerBanners } from './components/partner-banners/partner-banners';

@Component({
  selector: 'app-root',
  imports: [Footer, Header, PartnerBanners, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}
