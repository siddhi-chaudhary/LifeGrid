(function () {
    'use strict';

    document.documentElement.classList.add('lg-js');

    var yr = document.getElementById('lgYear');
    if (yr) yr.textContent = new Date().getFullYear();

    var nav = document.getElementById('lgNav');
    function onScroll() { if (nav) nav.classList.toggle('scrolled', window.scrollY > 8); }
    window.addEventListener('scroll', onScroll, { passive: true });
    onScroll();

    var burger = document.getElementById('lgBurger');
    var links = document.getElementById('lgLinks');
    function setMenu(open) {
        if (!burger || !nav) return;
        nav.classList.toggle('open', open);
        burger.setAttribute('aria-expanded', open ? 'true' : 'false');
    }
    if (burger) {
        burger.addEventListener('click', function () { setMenu(!nav.classList.contains('open')); });
    }
    if (links) {
        links.addEventListener('click', function (e) { if (e.target.tagName === 'A') setMenu(false); });
    }

    var items = document.querySelectorAll('.lg-reveal');
    var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduce || !('IntersectionObserver' in window)) {
        items.forEach(function (el) { el.classList.add('in'); });
    } else {
        var io = new IntersectionObserver(function (entries) {
            entries.forEach(function (en) {
                if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); }
            });
        }, { threshold: 0.12 });
        items.forEach(function (el) { io.observe(el); });
    }
})();