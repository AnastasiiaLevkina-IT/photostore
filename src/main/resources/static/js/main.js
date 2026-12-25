
document.addEventListener("DOMContentLoaded", function () {
    const menuButton = document.getElementById("mobileMenuBtn");
    const navigation = document.getElementById("mainNav");

    if (menuButton && navigation) {
        menuButton.addEventListener("click", function () {
            navigation.classList.toggle("open");
        });

        navigation.querySelectorAll("a").forEach(function (link) {
            link.addEventListener("click", function () {
                navigation.classList.remove("open");
            });
        });
    }
});
