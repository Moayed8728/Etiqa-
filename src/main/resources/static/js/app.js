document.documentElement.classList.add("js");

const menuToggle = document.querySelector("#nav-toggle");
const menu = document.querySelector("#site-menu");

if (menuToggle && menu) {
    const setMenuOpen = (open) => {
        menu.classList.toggle("open", open);
        menuToggle.setAttribute("aria-expanded", String(open));
    };
    menuToggle.addEventListener("click", () => setMenuOpen(!menu.classList.contains("open")));
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && menu.classList.contains("open")) {
            setMenuOpen(false);
            menuToggle.focus();
        }
    });
}

const payoutType = document.querySelector("#type");
const rewardOption = document.querySelector("#reward-option");
const evidence = document.querySelector("#evidence");

if (payoutType && rewardOption && evidence) {
    const rewardConfirmed = rewardOption.querySelector("input[type=checkbox]");
    const updateType = () => {
        const reward = payoutType.value === "REWARD";
        rewardOption.hidden = !reward;
        rewardConfirmed.required = reward;
        evidence.required = payoutType.value === "CLAIM";
    };
    payoutType.addEventListener("change", updateType);
    updateType();
}

const confirmation = document.querySelector("#confirmation");

if (confirmation && typeof confirmation.showModal === "function") {
    let pendingForm;
    let submitButton;
    let confirmedForm;

    document.addEventListener("submit", (event) => {
        const form = event.target;
        if (!form.matches("form[data-confirm]")) {
            return;
        }
        if (form === confirmedForm) {
            confirmedForm = undefined;
            return;
        }
        event.preventDefault();
        pendingForm = form;
        submitButton = event.submitter;
        confirmation.querySelector("[data-confirm-message]").textContent = form.dataset.confirm;
        confirmation.returnValue = "cancel";
        confirmation.showModal();
    });

    confirmation.addEventListener("close", () => {
        if (confirmation.returnValue === "proceed" && pendingForm) {
            confirmedForm = pendingForm;
            pendingForm.requestSubmit(submitButton || undefined);
            confirmedForm = undefined;
        }
        pendingForm = undefined;
        submitButton = undefined;
    });
}
